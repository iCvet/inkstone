package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.scheduler.DeadlineJob.Outcome;
import com.inkstone.support.MutableClock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessResourceFailureException;

/** 截止时刻扫描器框架（architecture.md 3.5、6.3，coding-standards 5-10）。 */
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
        assertThat(messages(Level.ERROR)).containsExactly("deadline job BROKEN failed to fetch due ids");
        assertThat(logs.list.stream()
                        .filter(e -> e.getLevel() == Level.ERROR)
                        .findFirst()
                        .orElseThrow()
                        .getThrowableProxy())
                .isNotNull();
        assertThat(messages(Level.DEBUG)).anyMatch(m -> m.startsWith("deadline job BROKEN still failing to fetch"));

        broken.fetchFailure = null;
        scanner.scanAll();

        assertThat(broken.done).containsExactly(1L);
        assertThat(messages(Level.INFO)).contains("deadline job BROKEN recovered");
        assertThat(messages(Level.ERROR)).hasSize(1);
    }

    @Test
    @DisplayName("同一条目持续失败只记一次 ERROR；该条目成功或不再到期后再失败重新记 ERROR")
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
    @DisplayName("一批取满且有进展时继续取下一批，不足一批即停止；同一 ID 在一次运行中只处理一次")
    void continuesWhileFullBatchesMakeProgress() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 250).toArray());

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.done).hasSize(250);
        assertThat(job.fetchCount).isEqualTo(3);
        assertThat(result)
                .extracting(JobRunResult::due, JobRunResult::processed)
                .containsExactly(250, 250);
    }

    @Test
    @DisplayName("一批取满但没有任何条目落库（均被其他实例处理或均失败）时停止，不空转")
    void stopsWhenFullBatchMakesNoProgress() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 100).toArray());
        job.skipAll = true;

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.fetchCount).isEqualTo(1);
        assertThat(result).extracting(JobRunResult::due, JobRunResult::skipped).containsExactly(100, 100);
    }

    @Test
    @DisplayName("API-404 单次运行每个任务至多 20 批，防止失控")
    void capsBatchesPerRun() {
        TableJob job =
                new TableJob("JOB").withDue(LongStream.rangeClosed(1, 2500).toArray());

        JobRunResult result = scanner(job).scanAll().getFirst();

        assertThat(job.fetchCount).isEqualTo(DeadlineScanner.MAX_BATCHES_PER_RUN);
        assertThat(result.processed()).isEqualTo(2000);
    }

    @Test
    @DisplayName("architecture.md 6.3 有到期条目时 INFO 记录批次结果，没有到期条目不记日志；运行期间 MDC 带 job")
    void logsBatchResultOnlyWhenDue() {
        TableJob idle = new TableJob("IDLE");
        TableJob busy = new TableJob("BUSY").withDue(1, 2);
        List<String> mdcJobs = new ArrayList<>();
        busy.onProcess = id -> mdcJobs.add(MDC.get("job"));

        scanner(idle, busy).scanAll();

        assertThat(messages(Level.INFO))
                .singleElement()
                .satisfies(m -> assertThat(m)
                        .startsWith("deadline job BUSY: due=2, processed=2, skipped=0, failed=0, duration="));
        assertThat(mdcJobs).containsOnly("BUSY");
        assertThat(MDC.get("job")).isNull();
    }

    @Test
    @DisplayName("任务返回 null 或含 null 元素按失败处理")
    void nullResultsAreFailures() {
        TableJob nullOutcome = new TableJob("NULL_OUTCOME").withDue(1);
        nullOutcome.nullOutcome = true;
        DeadlineJob nullIds = new DeadlineJob() {
            @Override
            public String name() {
                return "NULL_IDS";
            }

            @Override
            public List<Long> findDueIds(LocalDateTime now, int limit) {
                return null;
            }

            @Override
            public Outcome process(long id, LocalDateTime now) {
                throw new AssertionError("not called");
            }
        };

        List<JobRunResult> results = scanner(nullOutcome, nullIds).scanAll();

        assertThat(results.get(0).failed()).isEqualTo(1);
        assertThat(messages(Level.ERROR))
                .containsExactly(
                        "deadline job NULL_OUTCOME failed to process id 1",
                        "deadline job NULL_IDS failed to fetch due ids");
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

    private DeadlineScanner scanner(DeadlineJob... jobs) {
        return new DeadlineScanner(List.of(jobs), clock);
    }

    private List<String> messages(Level level) {
        return logs.list.stream()
                .filter(e -> e.getLevel() == level)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    /** 内存中的「业务表」：ID → 截止时刻，处理即移出到期集合。 */
    private final class TableJob implements DeadlineJob {

        private final String name;
        private final Map<Long, LocalDateTime> pending = new TreeMap<>();
        private final Set<Long> done = new TreeSet<>();
        private final Set<Long> failOn = new HashSet<>();
        private final Set<LocalDateTime> times = new HashSet<>();
        private RuntimeException fetchFailure;
        private boolean skipAll;
        private boolean nullOutcome;
        private int fetchCount;
        private Consumer<Long> onProcess = id -> {};

        TableJob(String name) {
            this.name = name;
        }

        TableJob withDue(long... ids) {
            for (long id : ids) {
                add(id, NOW.minusMinutes(1));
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

        @Override
        public String name() {
            return name;
        }

        @Override
        public List<Long> findDueIds(LocalDateTime now, int limit) {
            fetchCount++;
            calls.add(name + " fetch");
            times.add(now);
            if (fetchFailure != null) {
                throw fetchFailure;
            }
            return pending.entrySet().stream()
                    .filter(e -> !e.getValue().isAfter(now))
                    .map(Map.Entry::getKey)
                    .limit(limit)
                    .toList();
        }

        @Override
        public Outcome process(long id, LocalDateTime now) {
            calls.add(name + " " + id);
            times.add(now);
            onProcess.accept(id);
            if (failOn.contains(id)) {
                throw new IllegalStateException("boom " + id);
            }
            if (nullOutcome) {
                return null;
            }
            if (skipAll) {
                return Outcome.SKIPPED;
            }
            pending.remove(id);
            done.add(id);
            return Outcome.PROCESSED;
        }
    }
}
