package com.inkstone.scheduler;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * 截止时刻扫描器（architecture.md 3.5，ADR-004，NFR-018）：每 5 秒按注册顺序依次运行全部 {@link DeadlineJob}。每个任务按
 * {@code (截止列, id)} 升序<b>键集续批</b>（coding-standards 5-10）：取一批到期对象（≤ {@value #BATCH_SIZE}）→ 逐条调用
 * {@link DeadlineJob#process}（各自独立短事务）→ 以本批末行为游标取下一批，不论本批是否有落库；某批不足 {@value #BATCH_SIZE} 条或满
 * {@value #MAX_BATCHES_PER_RUN} 批即结束。同一 ID 在一次运行中只调用一次 {@code process}；失败或被其他实例锁住的条目本次不重试，留待之后的
 * 周期，因而持续失败的条目不会挡住其后的到期条目。
 *
 * <p>当前时刻取注入的 {@link Clock}（每批读一次，取 ID 与处理用同一时刻），测试中由 {@code MutableClock} / {@code TestSupportClock}
 * 推进；调度周期本身按真实时间。每个实例一个扫描线程；多实例安全由任务的逐条 {@code SKIP LOCKED} 复核保证。
 * {@link #scanAll()} 也供同步调用（测试辅助 API-404 {@code run_jobs = DEADLINE_SCAN}），与周期运行在本实例内串行。
 *
 * <p>周期自动运行受 {@code inkstone.scheduler.deadline-scan.auto-startup}（缺省 {@code true}）控制（architecture.md 3.5、6.5、6.6）：
 * {@code false} 时不启动周期线程，{@link #scanAll()} 照常可用。该属性只由后端集成测试基类设置。
 *
 * <p>停止与再启动（CR-T-009 R2-2）：{@link #stopAndAwait} 中断扫描线程，运行在条目之间与批之间检查中断、不再处理下一条或取下一批；等待
 * 超时时旧线程可能仍在处理当前条目，此时再 {@link #start()} 新建的线程要等它结束才开始扫描（{@code runLock}），同一时刻只有一个线程在
 * 扫描。
 *
 * <p>隔离与日志（architecture.md 6.3、coding-standards 4.2）：单条或单个任务的异常不影响其他条目与任务，周期执行体捕获 {@link Throwable}，
 * 调度线程不会因 {@link Error} 停止后续周期。取 ID 失败首次记 ERROR、持续失败记 DEBUG、恢复记 INFO；同一条目处理失败首次记 ERROR
 * （带堆栈）、之后仍失败记 DEBUG。批次结果：本次有落库记 INFO，只有跳过 / 失败记 DEBUG，没有到期条目不记日志。运行期间 MDC 带
 * {@code job=<任务名>}（批次结果日志也在其内）。
 */
@Component
public class DeadlineScanner implements SmartLifecycle {

    /** 扫描周期（按真实时间）。 */
    static final Duration INTERVAL = Duration.ofSeconds(5);

    /** 每批最多取的条数。 */
    public static final int BATCH_SIZE = 100;

    /** 单次运行每个任务最多取的批数（防止失控，API-404 {@code run_jobs} 同此上限）。 */
    public static final int MAX_BATCHES_PER_RUN = 20;

    /** 周期自动运行开关的属性名（architecture.md 6.5）。 */
    public static final String AUTO_STARTUP_PROPERTY = "inkstone.scheduler.deadline-scan.auto-startup";

    static final String MDC_JOB = "job";

    private static final Logger log = LoggerFactory.getLogger(DeadlineScanner.class);
    private static final AtomicInteger THREAD_SEQUENCE = new AtomicInteger();

    private final List<JobState> jobs;
    private final Clock clock;
    private final boolean autoStartup;
    private final Duration interval;
    private final ReentrantLock runLock = new ReentrantLock();
    private final String threadName = "deadline-scanner-" + THREAD_SEQUENCE.incrementAndGet();

    private volatile ScheduledExecutorService executor;

    @Autowired
    public DeadlineScanner(
            ObjectProvider<DeadlineJob> jobs,
            Clock clock,
            @Value("${" + AUTO_STARTUP_PROPERTY + ":true}") boolean autoStartup) {
        this(jobs.orderedStream().toList(), clock, autoStartup, INTERVAL);
    }

    DeadlineScanner(List<DeadlineJob> jobs, Clock clock) {
        this(jobs, clock, true, INTERVAL);
    }

    /** 单元测试用：缩短周期以便观察停止后再启动的行为。 */
    DeadlineScanner(List<DeadlineJob> jobs, Clock clock, Duration interval) {
        this(jobs, clock, true, interval);
    }

    private DeadlineScanner(List<DeadlineJob> jobs, Clock clock, boolean autoStartup, Duration interval) {
        Map<String, JobState> byName = new LinkedHashMap<>();
        for (DeadlineJob job : jobs) {
            if (byName.putIfAbsent(job.name(), new JobState(job)) != null) {
                throw new IllegalStateException("duplicate deadline job name: " + job.name());
            }
        }
        this.jobs = List.copyOf(byName.values());
        this.clock = clock;
        this.autoStartup = autoStartup;
        this.interval = interval;
    }

    @Override
    public boolean isAutoStartup() {
        return autoStartup;
    }

    @Override
    public synchronized void start() {
        if (executor != null) {
            return;
        }
        ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        });
        pool.scheduleWithFixedDelay(this::tick, interval.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);
        executor = pool;
    }

    @Override
    public synchronized void stop() {
        if (!stopAndAwait(INTERVAL)) {
            log.warn("deadline scanner did not stop in time");
        }
    }

    /**
     * 停止周期运行并等待进行中的批次结束，最长 {@code timeout}；返回 {@code true} 表示本实例已没有扫描在运行（含此前停止超时后仍在
     * 运行的旧线程与 {@link #scanAll()} 的同步调用），超时返回 {@code false}。测试数据重置第 1 步据此判定暂停是否完成（api/system.md
     * API-397，超时即该步失败）。超时后旧线程处理完当前条目即退出；其间再 {@link #start()} 的新线程等它结束才扫描。
     */
    public synchronized boolean stopAndAwait(Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        ScheduledExecutorService pool = executor;
        executor = null;
        try {
            if (pool != null) {
                pool.shutdownNow();
                if (!pool.awaitTermination(timeout.toNanos(), TimeUnit.NANOSECONDS)) {
                    return false;
                }
            }
            // 线程池已结束不代表没有周期在跑：此前停止超时的旧线程（或同步调用）可能仍持有 runLock
            if (!runLock.tryLock(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                return false;
            }
            runLock.unlock();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public boolean isRunning() {
        return executor != null;
    }

    /**
     * 按注册顺序运行一次全部任务，返回各任务的结果（同一顺序）。与周期运行串行：周期运行进行中时等待其结束。线程被中断时尽快返回，未运行
     * 的任务不出现在结果中。
     */
    public List<JobRunResult> scanAll() {
        runLock.lock();
        try {
            List<JobRunResult> results = new ArrayList<>(jobs.size());
            for (JobState state : jobs) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                results.add(run(state));
            }
            return results;
        } finally {
            runLock.unlock();
        }
    }

    /**
     * 周期运行的执行体：任何 {@link Throwable} 都不得逃逸——{@code scheduleWithFixedDelay} 遇到异常会静默取消之后的全部周期。
     */
    void tick() {
        try {
            scanAll();
        } catch (Throwable e) {
            log.error("deadline scan cycle failed", e);
        }
    }

    private JobRunResult run(JobState state) {
        String name = state.job.name();
        MDC.put(MDC_JOB, name);
        long start = System.nanoTime();
        Set<Long> attempted = new HashSet<>();
        int processed = 0;
        int skipped = 0;
        int failed = 0;
        boolean completed = false;
        try {
            DueItem after = null;
            for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
                if (Thread.currentThread().isInterrupted()) {
                    // 停止中：不再取下一批
                    return result(name, attempted.size(), processed, skipped, failed, start);
                }
                LocalDateTime now = LocalDateTime.now(clock);
                List<DueItem> items = state.fetch(now, after);
                if (items == null) {
                    break;
                }
                for (DueItem item : items) {
                    if (Thread.currentThread().isInterrupted()) {
                        return result(name, attempted.size(), processed, skipped, failed, start);
                    }
                    if (!attempted.add(item.id())) {
                        continue;
                    }
                    switch (state.process(item.id(), now)) {
                        case PROCESSED -> processed++;
                        case SKIPPED -> skipped++;
                        case FAILED -> failed++;
                    }
                }
                if (items.size() < BATCH_SIZE) {
                    completed = true;
                    break;
                }
                after = items.getLast();
                completed = batch == MAX_BATCHES_PER_RUN - 1;
            }
            JobRunResult result = result(name, attempted.size(), processed, skipped, failed, start);
            logResult(result);
            return result;
        } finally {
            if (completed) {
                // 本次未再取到的条目（已被处理或不再到期）移出「已记过 ERROR」，之后再失败重新记 ERROR
                state.failing.retainAll(attempted);
            }
            MDC.remove(MDC_JOB);
        }
    }

    /** 有落库记 INFO；只有跳过 / 失败记 DEBUG；没有到期条目不记（architecture.md 6.3「扫描批次结果」）。 */
    private static void logResult(JobRunResult result) {
        if (result.due() == 0) {
            return;
        }
        String format = "deadline job {}: due={}, processed={}, skipped={}, failed={}, duration={}ms";
        Object[] args = {
            result.job(),
            result.due(),
            result.processed(),
            result.skipped(),
            result.failed(),
            result.duration().toMillis()
        };
        if (result.processed() > 0) {
            log.info(format, args);
        } else {
            log.debug(format, args);
        }
    }

    private static JobRunResult result(String name, int due, int processed, int skipped, int failed, long start) {
        return new JobRunResult(name, due, processed, skipped, failed, Duration.ofNanos(System.nanoTime() - start));
    }

    /** 单条处理在扫描器内的结果：任务返回的两种结果，加上抛出异常。 */
    private enum ItemResult {
        PROCESSED,
        SKIPPED,
        FAILED
    }

    /** 一个任务及其失败记录；只在持有 {@link #runLock} 时读写。 */
    private static final class JobState {

        private final DeadlineJob job;

        /** 处理失败且已记过 ERROR 的 ID。 */
        private final Set<Long> failing = new HashSet<>();

        /** 取 ID 处于失败状态（已记过 ERROR）。 */
        private boolean fetchFailing;

        JobState(DeadlineJob job) {
            this.job = job;
        }

        /**
         * 取一批到期对象；失败（含抛出 {@link LinkageError} / {@link AssertionError}，返回 {@code null} 或含 {@code null} 元素）返回
         * {@code null}。
         */
        List<DueItem> fetch(LocalDateTime now, DueItem after) {
            try {
                // List.copyOf 拒绝 null 列表与 null 元素：按取 ID 失败处理
                List<DueItem> items = List.copyOf(job.findDue(now, after, BATCH_SIZE));
                if (fetchFailing) {
                    fetchFailing = false;
                    log.info("deadline job {} recovered", job.name());
                }
                return items;
            } catch (Exception | LinkageError | AssertionError e) {
                if (!fetchFailing) {
                    fetchFailing = true;
                    log.error("deadline job {} failed to fetch due items", job.name(), e);
                } else {
                    log.debug("deadline job {} still failing to fetch due items: {}", job.name(), e.toString());
                }
                return null;
            }
        }

        /** 处理一条；异常（含 {@link LinkageError} / {@link AssertionError}、返回 {@code null}）计为失败。 */
        ItemResult process(long id, LocalDateTime now) {
            try {
                DeadlineJob.Outcome outcome = Objects.requireNonNull(job.process(id, now), "process returned null");
                failing.remove(id);
                return outcome == DeadlineJob.Outcome.PROCESSED ? ItemResult.PROCESSED : ItemResult.SKIPPED;
            } catch (Exception | LinkageError | AssertionError e) {
                if (failing.add(id)) {
                    log.error("deadline job {} failed to process id {}", job.name(), id, e);
                } else {
                    log.debug("deadline job {} still failing to process id {}: {}", job.name(), id, e.toString());
                }
                return ItemResult.FAILED;
            }
        }
    }
}
