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
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * 截止时刻扫描器（architecture.md 3.5，ADR-004，NFR-018）：每 5 秒按注册顺序依次运行全部 {@link DeadlineJob}。每个任务：无锁取一批到期 ID
 * （≤ {@value #BATCH_SIZE}）→ 逐条调用 {@link DeadlineJob#process}（各自独立短事务）；一批取满且有进展时继续取下一批，单次运行每个任务至多
 * {@value #MAX_BATCHES_PER_RUN} 批，同一 ID 在一次运行中只处理一次。
 *
 * <p>当前时刻取注入的 {@link Clock}（每批读一次，取 ID 与处理用同一时刻），测试中由 {@code MutableClock} / {@code TestSupportClock}
 * 推进；调度周期本身按真实时间。每个实例一个扫描线程；多实例安全由任务的逐条 {@code SKIP LOCKED} 复核保证。
 * {@link #scanAll()} 也供同步调用（测试辅助 API-404 {@code run_jobs = DEADLINE_SCAN}），与周期运行在本实例内串行。
 *
 * <p>隔离与日志（architecture.md 6.3、coding-standards 4.2）：单条或单个任务的异常不影响其他条目与任务。取 ID 失败首次记 ERROR、持续失败
 * 记 DEBUG、恢复记 INFO；同一条目处理失败首次记 ERROR（带堆栈）、之后仍失败记 DEBUG（失败条目下个周期仍到期，会被反复重试）。有到期
 * 条目时以 INFO 记录批次结果，没有到期条目不记日志。运行期间 MDC 带 {@code job=<任务名>}。
 */
@Component
public class DeadlineScanner implements SmartLifecycle {

    /** 扫描周期（按真实时间）。 */
    static final Duration INTERVAL = Duration.ofSeconds(5);

    /** 每批最多取的 ID 数。 */
    public static final int BATCH_SIZE = 100;

    /** 单次运行每个任务最多取的批数（防止失控，API-404 {@code run_jobs} 同此上限）。 */
    public static final int MAX_BATCHES_PER_RUN = 20;

    static final String MDC_JOB = "job";

    private static final Logger log = LoggerFactory.getLogger(DeadlineScanner.class);
    private static final AtomicInteger THREAD_SEQUENCE = new AtomicInteger();

    private final List<JobState> jobs;
    private final Clock clock;
    private final ReentrantLock runLock = new ReentrantLock();
    private final String threadName = "deadline-scanner-" + THREAD_SEQUENCE.incrementAndGet();

    private volatile ScheduledExecutorService executor;

    @Autowired
    public DeadlineScanner(ObjectProvider<DeadlineJob> jobs, Clock clock) {
        this(jobs.orderedStream().toList(), clock);
    }

    DeadlineScanner(List<DeadlineJob> jobs, Clock clock) {
        Map<String, JobState> byName = new LinkedHashMap<>();
        for (DeadlineJob job : jobs) {
            if (byName.putIfAbsent(job.name(), new JobState(job)) != null) {
                throw new IllegalStateException("duplicate deadline job name: " + job.name());
            }
        }
        this.jobs = List.copyOf(byName.values());
        this.clock = clock;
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
        pool.scheduleWithFixedDelay(this::tick, INTERVAL.toMillis(), INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
        executor = pool;
    }

    @Override
    public synchronized void stop() {
        ScheduledExecutorService pool = executor;
        if (pool == null) {
            return;
        }
        executor = null;
        pool.shutdownNow();
        try {
            if (!pool.awaitTermination(INTERVAL.toSeconds(), TimeUnit.SECONDS)) {
                log.warn("deadline scanner did not stop in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return executor != null;
    }

    /**
     * 按注册顺序运行一次全部任务，返回各任务的结果（同一顺序）。与周期运行串行：周期运行进行中时等待其结束。线程被中断
     * 时尽快返回，未运行的任务不出现在结果中。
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

    /** 周期运行：异常不得逃逸，否则周期调度会被取消。 */
    private void tick() {
        try {
            scanAll();
        } catch (RuntimeException e) {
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
            for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
                LocalDateTime now = LocalDateTime.now(clock);
                List<Long> ids = state.fetch(now);
                if (ids == null) {
                    break;
                }
                int processedInBatch = 0;
                for (long id : ids) {
                    if (Thread.currentThread().isInterrupted()) {
                        return result(name, attempted.size(), processed, skipped, failed, start);
                    }
                    if (!attempted.add(id)) {
                        continue;
                    }
                    switch (state.process(id, now)) {
                        case PROCESSED -> {
                            processed++;
                            processedInBatch++;
                        }
                        case SKIPPED -> skipped++;
                        case FAILED -> failed++;
                    }
                }
                completed = ids.size() < BATCH_SIZE || processedInBatch == 0 || batch == MAX_BATCHES_PER_RUN - 1;
                if (completed) {
                    break;
                }
            }
        } finally {
            if (completed) {
                // 本次未再取到的条目（已被处理或不再到期）移出「已记过 ERROR」，之后再失败重新记 ERROR
                state.failing.retainAll(attempted);
            }
            MDC.remove(MDC_JOB);
        }
        JobRunResult result = result(name, attempted.size(), processed, skipped, failed, start);
        if (result.due() > 0) {
            log.info(
                    "deadline job {}: due={}, processed={}, skipped={}, failed={}, duration={}ms",
                    name,
                    result.due(),
                    processed,
                    skipped,
                    failed,
                    result.duration().toMillis());
        }
        return result;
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

        /** 取到期 ID；失败（含返回 {@code null} 或含 {@code null} 元素）返回 {@code null}。 */
        List<Long> fetch(LocalDateTime now) {
            try {
                // List.copyOf 拒绝 null 列表与 null 元素：按取 ID 失败处理
                List<Long> ids = List.copyOf(job.findDueIds(now, BATCH_SIZE));
                if (fetchFailing) {
                    fetchFailing = false;
                    log.info("deadline job {} recovered", job.name());
                }
                return ids;
            } catch (RuntimeException e) {
                if (!fetchFailing) {
                    fetchFailing = true;
                    log.error("deadline job {} failed to fetch due ids", job.name(), e);
                } else {
                    log.debug("deadline job {} still failing to fetch due ids: {}", job.name(), e.toString());
                }
                return null;
            }
        }

        /** 处理一条；异常（含返回 {@code null}）计为失败。 */
        ItemResult process(long id, LocalDateTime now) {
            try {
                DeadlineJob.Outcome outcome = Objects.requireNonNull(job.process(id, now), "process returned null");
                failing.remove(id);
                return outcome == DeadlineJob.Outcome.PROCESSED ? ItemResult.PROCESSED : ItemResult.SKIPPED;
            } catch (RuntimeException e) {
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
