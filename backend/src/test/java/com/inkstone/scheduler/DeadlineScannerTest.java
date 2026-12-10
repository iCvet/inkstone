package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.support.Latches;
import com.inkstone.support.MutableClock;
import com.inkstone.support.Poll;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DataAccessResourceFailureException;

/** 截止时刻扫描器框架（architecture.md 3.5、6.3，coding-standards 5-10、8.3-8）。 */
class DeadlineScannerTest {

    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-21T15:05:12");

    private final MutableClock clock = MutableClock.at("2026-11-21T15:05:12");
    private final List<String> calls = new ArrayList<>();

    private final Logger logger = (Logger) LoggerFactory.getLogger(DeadlineScanner.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void setUp() {
        logs.start();
        logger.addAppender(logs);
        logger.setLevel(Level.DEBUG);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
        logger.setLevel(null);
    }

    @Test
    @DisplayName("architecture.md 3.5 按注册顺序依次运行各任务，逐条处理到期 ID；取 ID 与处理用同一批次时刻（注入的 Clock）")
    void runsJobsInOrderAndProcessesEachIdWithBatchTime() {
        TableJob first = new TableJob("FIRST").withDue(1, 2);
        TableJob second = new TableJob("SECOND").withDue(7);

        List<JobRunResult> results = scanner(first, second).scanAll();

        assertThat(calls).containsExactly("FIRST fetch", "FIRST 1", "FIRST 2", "SECOND fetch", "SECOND 7");
        assertThat(first.times).containsOnly(NOW);
        assertThat(second.times).containsOnly(NOW);
        assertThat(results).extracting(JobRunResult::job).containsExactly("FIRST", "SECOND");
        assertThat(results.get(0))
                .extracting(JobRunResult::due, JobRunResult::processed)
                .containsExactly(2, 2);
    }

    @Test
    @DisplayName("NFR-018 只处理截止时刻 ≤ 当前时刻的条目；推进时钟后到期的条目在下次运行中处理")
    void processesOnlyDueItemsAndPicksUpAfterClockAdvances() {
        TableJob job = new TableJob("JOB");
        job.add(1, NOW.minusSeconds(1));
        job.add(2, NOW);
        job.add(3, NOW.plusSeconds(1));
        DeadlineScanner scanner = scanner(job);

        scanner.scanAll();
        assertThat(job.done).containsExactlyInAnyOrder(1L, 2L);

        clock.advance(Duration.ofSeconds(1));
        scanner.scanAll();
        assertThat(job.done).containsExactlyInAnyOrder(1L, 2L, 3L);
    }

    @Test
    @DisplayName("单条处理异常不影响同批其他条目，也不影响后续任务")
    void itemFailureDoesNotAffectOthers() {
        TableJob failing = new TableJob("FAILING").withDue(1, 2, 3).failingOn(2);
        TableJob next = new TableJob("NEXT").withDue(9);

        List<JobRunResult> results = scanner(failing, next).scanAll();

        assertThat(failing.done).containsExactlyInAnyOrder(1L, 3L);
        assertThat(next.done).containsExactly(9L);
        assertThat(results.get(0))
                .extracting(JobRunResult::due, JobRunResult::processed, JobRunResult::failed)
                .containsExactly(3, 2, 1);
    }

    @Test
    @DisplayName("取 ID 异常不影响其他任务：首次 ERROR（带堆栈）、持续失败 DEBUG、恢复 INFO")
    void fetchFailureIsIsolatedAndLoggedOnce() {
        TableJob broken = new TableJob("BROKEN").withDue(1);
        broken.fetchFailure = new DataAccessResourceFailureException("db down");
        TableJob next = new TableJob("NEXT").withDue(9);
        DeadlineScanner scanner = scanner(broken, next);

        scanner.scanAll();
        scanner.scanAll();

        assertThat(next.done).containsExactly(9L);
        assertThat(messages(Level.ERROR)).containsExactly("deadline job BROKEN failed to fetch due items");
        assertThat(events(Level.ERROR).getFirst().getThrowableProxy()).isNotNull();
        assertThat(messages(Level.DEBUG)).anyMatch(m -> m.startsWith("deadline job BROKEN still failing to fetch"));

        broken.fetchFailure = null;
        scanner.scanAll();

        assertThat(broken.done).containsExactly(1L);
        assertThat(messages(Level.INFO)).contains("deadline job BROKEN recovered");
        assertThat(messages(Level.ERROR)).hasSize(1);
    }

    @Test
    @DisplayName("同一条目持续失败只记一次 ERROR；该条目成功后再失败重新记 ERROR")
    void repeatedItemFailureLogsErrorOnce() {
        TableJob job = new TableJob("JOB").withDue(5).failingOn(5);
        DeadlineScanner scanner = scanner(job);

        scanner.scanAll();
        scanner.scanAll();
        scanner.scanAll();
        assertThat(messages(Level.ERROR)).containsExactly("deadline job JOB failed to process id 5");

        job.failOn.clear();
        scanner.scanAll();
        job.add(5, NOW);
        job.failOn.add(5L);
        scanner.scanAll();

        assertThat(messages(Level.ERROR)).hasSize(2);
    }

    @Test
    @DisplayName("8.3-8 键集续批：续批传入的 after 等于上一批末行；某批不足 100 条即结束")
    void continuesFromLastRowOfPreviousBatch() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 250).toArray());

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.afters)
                .containsExactly(null, new DueItem(100, job.deadlineOf(100)), new DueItem(200, job.deadlineOf(200)));
        assertThat(job.done).hasSize(250);
        assertThat(result)
                .extracting(JobRunResult::due, JobRunResult::processed)
                .containsExactly(250, 250);
    }

    @Test
    @DisplayName("8.3-8 恰好取满一批后再取一次空批即结束")
    void endsOnEmptyBatchAfterFullOne() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 100).toArray());

        scanner(job).scanAll();

        assertThat(job.fetchCount).isEqualTo(2);
        assertThat(job.done).hasSize(100);
    }

    @Test
    @DisplayName("8.3-8 队首 ≥ 100 条持续失败时，其后的到期条目在同一次 scanAll() 中被处理")
    void failingHeadDoesNotBlockLaterItems() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 130).toArray());
        LongStream.rangeClosed(1, 100).forEach(job.failOn::add);

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.done)
                .containsExactlyElementsOf(
                        LongStream.rangeClosed(101, 130).boxed().toList());
        assertThat(result)
                .extracting(JobRunResult::due, JobRunResult::processed, JobRunResult::failed)
                .containsExactly(130, 30, 100);
    }

    @Test
    @DisplayName("8.3-8 队首 ≥ 100 条均被跳过（被其他实例锁住）时，其后的到期条目在同一次 scanAll() 中被处理")
    void skippedHeadDoesNotBlockLaterItems() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 120).toArray());
        LongStream.rangeClosed(1, 100).forEach(job.skipOn::add);

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.done).hasSize(20).allMatch(id -> id > 100);
        assertThat(result)
                .extracting(JobRunResult::skipped, JobRunResult::processed)
                .containsExactly(100, 20);
    }

    @Test
    @DisplayName("8.3-8 同一 ID 一次运行只调用一次 process（即使续批再次取回该 ID）")
    void processesEachIdAtMostOncePerRun() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 150).toArray());
        job.failOn.add(7L);
        // 模拟该行在两批之间截止时刻被顺延到续批范围内：第二批再次取回 ID 7
        job.repeatInNextBatch = 7L;

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.processCalls.get(7L)).isEqualTo(1);
        assertThat(job.done).hasSize(149);
        assertThat(result)
                .extracting(JobRunResult::due, JobRunResult::processed, JobRunResult::failed)
                .containsExactly(150, 149, 1);
    }

    @Test
    @DisplayName("API-404 单次运行每个任务至多 20 批，满 20 批即结束")
    void capsBatchesPerRun() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 2500).toArray());

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.fetchCount).isEqualTo(DeadlineScanner.MAX_BATCHES_PER_RUN);
        assertThat(result.processed()).isEqualTo(2000);
    }

    @Test
    @DisplayName("architecture.md 6.3 有落库时 INFO 记录批次结果且带 MDC job；只有跳过 / 失败记 DEBUG；没有到期条目不记日志")
    void logsBatchResultByOutcome() {
        TableJob idle = new TableJob("IDLE");
        TableJob busy = new TableJob("BUSY").withDue(1, 2);
        TableJob blocked = new TableJob("BLOCKED").withDue(3);
        blocked.skipOn.add(3L);
        List<String> mdcJobs = new ArrayList<>();
        busy.onProcess = id -> mdcJobs.add(MDC.get("job"));

        scanner(idle, busy, blocked).scanAll();

        assertThat(events(Level.INFO)).singleElement().satisfies(event -> {
            assertThat(event.getFormattedMessage())
                    .startsWith("deadline job BUSY: due=2, processed=2, skipped=0, failed=0, duration=");
            assertThat(event.getMDCPropertyMap()).containsEntry("job", "BUSY");
        });
        assertThat(messages(Level.DEBUG))
                .anyMatch(m -> m.startsWith("deadline job BLOCKED: due=1, processed=0, skipped=1, failed=0"))
                .noneMatch(m -> m.startsWith("deadline job IDLE"));
        assertThat(mdcJobs).containsOnly("BUSY");
        assertThat(MDC.get("job")).isNull();
    }

    @Test
    @DisplayName("任务返回 null、含 null 元素或抛 AssertionError / LinkageError 按失败处理，不影响其他任务")
    void nullResultsAndErrorsAreFailures() {
        TableJob nullOutcome = new TableJob("NULL_OUTCOME").withDue(1);
        nullOutcome.nullOutcome = true;
        TableJob assertion = new TableJob("ASSERTION").withDue(2);
        assertion.processError = new AssertionError("broken invariant");
        TableJob linkage = new TableJob("LINKAGE").withDue(3);
        linkage.fetchError = new NoClassDefFoundError("Missing");
        DeadlineJob nullItems = fixedJob("NULL_ITEMS", null);
        TableJob next = new TableJob("NEXT").withDue(9);

        List<JobRunResult> results =
                scanner(nullOutcome, assertion, linkage, nullItems, next).scanAll();

        assertThat(results).extracting(JobRunResult::failed).containsExactly(1, 1, 0, 0, 0);
        assertThat(next.done).containsExactly(9L);
        assertThat(messages(Level.ERROR))
                .containsExactly(
                        "deadline job NULL_OUTCOME failed to process id 1",
                        "deadline job ASSERTION failed to process id 2",
                        "deadline job LINKAGE failed to fetch due items",
                        "deadline job NULL_ITEMS failed to fetch due items");
    }

    @Test
    @DisplayName("tick 健壮性：任务抛出 Error 逃出本次运行后记 ERROR，下一周期仍运行，其他任务照常处理")
    void tickSurvivesErrors() {
        TableJob fatal = new TableJob("FATAL").withDue(1);
        fatal.processError = new StackOverflowError("deep");
        TableJob next = new TableJob("NEXT").withDue(9);
        DeadlineScanner scanner = scanner(fatal, next);

        scanner.tick();
        assertThat(messages(Level.ERROR)).containsExactly("deadline scan cycle failed");
        assertThat(MDC.get("job")).isNull();

        fatal.processError = null;
        next.add(10, NOW);
        scanner.tick();

        assertThat(fatal.done).containsExactly(1L);
        assertThat(next.done).containsExactly(9L, 10L);
    }

    @Test
    @DisplayName("任务名重复时启动失败")
    void rejectsDuplicateJobNames() {
        assertThatThrownBy(() -> scanner(new TableJob("SAME"), new TableJob("SAME")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SAME");
    }

    @Test
    @DisplayName("生命周期：启动后运行中，停止后不再运行，重复启停无副作用")
    void lifecycle() {
        DeadlineScanner scanner = scanner();

        scanner.start();
        scanner.start();
        assertThat(scanner.isRunning()).isTrue();

        scanner.stop();
        scanner.stop();
        assertThat(scanner.isRunning()).isFalse();
    }

    @Test
    @DisplayName("CR-T-009 R2-2 线程被中断（停止中）时处理完当前条目即结束，不再取下一批；已处理的照常记批次结果")
    void interruptStopsBeforeNextBatch() {
        TableJob job = new TableJob("a").withDue(LongStream.rangeClosed(1, 150).toArray());
        job.onProcess = id -> {
            if (id == DeadlineScanner.BATCH_SIZE) {
                Thread.currentThread().interrupt();
            }
        };
        DeadlineScanner scanner = scanner(job);

        try {
            scanner.scanAll();
        } finally {
            Thread.interrupted();
        }

        assertThat(job.fetchCount).isEqualTo(1);
        assertThat(job.done).hasSize(DeadlineScanner.BATCH_SIZE);
        // CR-T-133 建议 2：中断提前结束时已落库的条目照常记批次结果 INFO
        assertThat(messages(Level.INFO)).singleElement().asString().contains("due=100", "processed=100");
    }

    @Test
    @DisplayName("CR-T-009 R2-2 停止等待超时（替身阻塞）后再启动：旧线程结束前新线程不扫描，任一时刻只有一个线程在扫描；旧线程结束后正常运行")
    void restartAfterStopTimeoutNeverRunsTwoScans() throws Exception {
        BlockingJob job = new BlockingJob();
        DeadlineScanner scanner = new DeadlineScanner(List.of(job), clock, Duration.ofMillis(100));

        scanner.start();
        try {
            assertThat(job.blocked.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(scanner.stopAndAwait(Duration.ofMillis(200))).isFalse();

            scanner.start();
            Thread.sleep(600);
            assertThat(job.fetches).as("新线程在旧线程结束前不取 ID").hasValue(1);

            job.release.countDown();
            Poll.until(
                    Duration.ofSeconds(5), "new scan thread runs after old one finished", () -> job.fetches.get() >= 3);
            assertThat(job.maxConcurrent).hasValue(1);
            assertThat(job.processed).hasValue(1);
        } finally {
            job.release.countDown();
            assertThat(scanner.stopAndAwait(Duration.ofSeconds(5))).isTrue();
        }
    }

    @Test
    @DisplayName("CR-T-133 问题 1 停止超时后再启动、立即再停止：旧线程仍在扫描时 stopAndAwait 返回 false（含未启动时），旧线程结束后返回 true")
    void stopAndAwaitWaitsForScanOfEarlierThread() throws Exception {
        BlockingJob job = new BlockingJob();
        DeadlineScanner scanner = new DeadlineScanner(List.of(job), clock, Duration.ofMillis(100));

        scanner.start();
        try {
            assertThat(job.blocked.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(scanner.stopAndAwait(Duration.ofMillis(200))).isFalse();

            scanner.start();
            assertThat(scanner.stopAndAwait(Duration.ofMillis(200))).isFalse();
            assertThat(scanner.isRunning()).isFalse();
            assertThat(scanner.stopAndAwait(Duration.ofMillis(200)))
                    .as("未在运行但旧线程仍在扫描")
                    .isFalse();

            job.release.countDown();
            assertThat(scanner.stopAndAwait(Duration.ofSeconds(5))).isTrue();
            assertThat(job.processed).hasValue(1);
        } finally {
            job.release.countDown();
        }
    }

    @Test
    @DisplayName("architecture.md 6.5 自动运行开关不写入任何 application*.yml（缺省 true，只由集成测试基类设置）")
    void autoStartupPropertyNotInApplicationYaml() throws IOException {
        Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath*:application*.yml");

        assertThat(files).isNotEmpty();
        for (Resource file : files) {
            try (InputStream in = file.getInputStream()) {
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertThat(text).as(file.getFilename()).doesNotContain("deadline-scan");
            }
        }
    }

    private DeadlineScanner scanner(DeadlineJob... jobs) {
        return new DeadlineScanner(List.of(jobs), clock);
    }

    private static DeadlineJob fixedJob(String name, List<DueItem> items) {
        return new DeadlineJob() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public List<DueItem> findDue(LocalDateTime now, DueItem after, int limit) {
                return items;
            }

            @Override
            public Outcome process(long id, LocalDateTime now) {
                throw new AssertionError("not called");
            }
        };
    }

    private List<ILoggingEvent> events(Level level) {
        return logs.list.stream().filter(e -> e.getLevel() == level).toList();
    }

    private List<String> messages(Level level) {
        return events(level).stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    /** 第一次处理时阻塞且不响应中断（模拟停止等待期间不结束的批次）；统计取 ID 次数与同时在扫描的线程数。 */
    private static final class BlockingJob implements DeadlineJob {

        final CountDownLatch blocked = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger fetches = new AtomicInteger();
        final AtomicInteger processed = new AtomicInteger();
        final AtomicInteger active = new AtomicInteger();
        final AtomicInteger maxConcurrent = new AtomicInteger();

        @Override
        public String name() {
            return "blocking";
        }

        @Override
        public List<DueItem> findDue(LocalDateTime now, DueItem after, int limit) {
            enter();
            try {
                return fetches.incrementAndGet() == 1 ? List.of(new DueItem(1, now)) : List.of();
            } finally {
                active.decrementAndGet();
            }
        }

        @Override
        public Outcome process(long id, LocalDateTime now) {
            enter();
            try {
                blocked.countDown();
                Latches.awaitIgnoringInterrupts(release);
                processed.incrementAndGet();
                return Outcome.PROCESSED;
            } finally {
                active.decrementAndGet();
            }
        }

        private void enter() {
            maxConcurrent.accumulateAndGet(active.incrementAndGet(), Math::max);
        }
    }

    /** 内存中的「业务表」：ID → 截止时刻，按 (截止时刻, ID) 键集续批取到期条目，处理即移出。 */
    private final class TableJob implements DeadlineJob {

        private static final Comparator<DueItem> ORDER =
                Comparator.comparing(DueItem::sortAt).thenComparingLong(DueItem::id);

        private final String name;
        private final Map<Long, LocalDateTime> pending = new HashMap<>();
        private final Set<Long> done = new TreeSet<>();
        private final Set<Long> failOn = new HashSet<>();
        private final Set<Long> skipOn = new HashSet<>();
        private final Set<LocalDateTime> times = new HashSet<>();
        private final List<DueItem> afters = new ArrayList<>();
        private final Map<Long, Integer> processCalls = new HashMap<>();
        private RuntimeException fetchFailure;
        private Error fetchError;
        private Error processError;
        private boolean nullOutcome;
        private Long repeatInNextBatch;
        private int fetchCount;
        private Consumer<Long> onProcess = id -> {};

        TableJob(String name) {
            this.name = name;
        }

        /** 依次加入到期条目，截止时刻按 ID 递增（ID 1 最早），均已到期。 */
        TableJob withDue(long... ids) {
            for (long id : ids) {
                add(id, NOW.minusDays(1).plusSeconds(id));
            }
            return this;
        }

        TableJob failingOn(long id) {
            failOn.add(id);
            return this;
        }

        void add(long id, LocalDateTime deadline) {
            pending.put(id, deadline);
        }

        LocalDateTime deadlineOf(long id) {
            return NOW.minusDays(1).plusSeconds(id);
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public List<DueItem> findDue(LocalDateTime now, DueItem after, int limit) {
            fetchCount++;
            afters.add(after);
            calls.add(name + " fetch");
            times.add(now);
            if (fetchFailure != null) {
                throw fetchFailure;
            }
            if (fetchError != null) {
                throw fetchError;
            }
            List<DueItem> batch = new ArrayList<>(pending.entrySet().stream()
                    .map(e -> new DueItem(e.getKey(), e.getValue()))
                    .filter(item -> !item.sortAt().isAfter(now))
                    .filter(item -> after == null || ORDER.compare(item, after) > 0)
                    .sorted(ORDER)
                    .limit(limit)
                    .toList());
            if (after != null && repeatInNextBatch != null && pending.containsKey(repeatInNextBatch)) {
                batch.addFirst(new DueItem(repeatInNextBatch, pending.get(repeatInNextBatch)));
            }
            return batch;
        }

        @Override
        public Outcome process(long id, LocalDateTime now) {
            calls.add(name + " " + id);
            times.add(now);
            processCalls.merge(id, 1, Integer::sum);
            onProcess.accept(id);
            if (processError != null) {
                throw processError;
            }
            if (failOn.contains(id)) {
                throw new IllegalStateException("boom " + id);
            }
            if (nullOutcome) {
                return null;
            }
            if (skipOn.contains(id)) {
                return Outcome.SKIPPED;
            }
            pending.remove(id);
            done.add(id);
            return Outcome.PROCESSED;
        }
    }
}
