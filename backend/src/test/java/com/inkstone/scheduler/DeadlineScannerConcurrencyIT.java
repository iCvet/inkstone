package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 多实例安全（architecture.md 3.5、tasks.md T-008 DoD）：两个扫描器实例（各自的任务对象，模拟两个应用实例）在真实 MySQL 上同时处理同一批
 * 到期数据，每条只被处理一次。实例直接构造、不启动周期调度，用 {@link DeadlineScanner#scanAll()} 同时开跑。
 */
@Tag("concurrency")
class DeadlineScannerConcurrencyIT extends IntegrationTestBase {

    private static final String TABLE = "it_deadline_concurrency";
    private static final int DUE = 150;
    private static final int NOT_DUE = 5;

    /** 复核加锁后持锁 3 毫秒：两个实例按同一顺序处理，确保一方确实会遇到另一方锁住的行。 */
    private static final Duration HOLD_LOCK = Duration.ofMillis(3);

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private final MutableClock clock = MutableClock.at("2026-11-21T15:05:12");

    private SampleDeadlineJob jobA;
    private SampleDeadlineJob jobB;

    @BeforeEach
    void setUp() {
        jobA = new SampleDeadlineJob(TABLE, "A", jdbc, transactionTemplate, HOLD_LOCK);
        jobB = new SampleDeadlineJob(TABLE, "B", jdbc, transactionTemplate, HOLD_LOCK);
        jobA.createTable();
        jobA.deleteAll();
    }

    @AfterEach
    void tearDown() {
        jobA.dropTable();
    }

    @RepeatedTest(5)
    @DisplayName("T-008 两个扫描器实例并发处理同一批数据，每条只被处理一次；未到期的不处理")
    void twoInstancesProcessEachItemExactlyOnce() throws Exception {
        LocalDateTime now = LocalDateTime.now(clock);
        for (long id = 1; id <= DUE; id++) {
            // 截止时刻分布在 now 之前与 now 当刻
            jobA.insert(id, now.minusSeconds(id % 3));
        }
        for (long id = DUE + 1; id <= DUE + NOT_DUE; id++) {
            jobA.insert(id, now.plusSeconds(1));
        }
        DeadlineScanner instanceA = new DeadlineScanner(List.of(jobA), clock);
        DeadlineScanner instanceB = new DeadlineScanner(List.of(jobB), clock);

        List<JobRunResult> results = runConcurrently(instanceA, instanceB);

        Map<Long, Integer> counts = jobA.processCounts();
        for (long id = 1; id <= DUE; id++) {
            assertThat(counts.get(id)).as("process count of id %d", id).isEqualTo(1);
            assertThat(jobA.status(id)).isEqualTo("DONE");
        }
        for (long id = DUE + 1; id <= DUE + NOT_DUE; id++) {
            assertThat(counts.get(id)).isZero();
            assertThat(jobA.status(id)).isEqualTo("PENDING");
        }
        assertThat(results.stream().mapToInt(JobRunResult::processed).sum()).isEqualTo(DUE);
        assertThat(results).allSatisfy(result -> assertThat(result.failed()).isZero());
        // 两个实例都处理了一部分：确实并发，而不是一方先处理完全部
        assertThat(jobA.processedBy("A")).isPositive();
        assertThat(jobA.processedBy("B")).isPositive();
        assertThat(jobA.processedBy("A") + jobA.processedBy("B")).isEqualTo(DUE);
    }

    private static List<JobRunResult> runConcurrently(DeadlineScanner... scanners) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(scanners.length);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<JobRunResult>> futures = Arrays.stream(scanners)
                    .map(scanner -> pool.submit(() -> {
                        start.await();
                        return scanner.scanAll().getFirst();
                    }))
                    .toList();
            start.countDown();
            List<JobRunResult> results = new ArrayList<>();
            for (Future<JobRunResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
