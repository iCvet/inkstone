package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.IntegrationTestBase;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 普通集成测试上下文中的扫描器（architecture.md 6.6）：{@link IntegrationTestBase} 关闭周期自动运行，扫描只在调用
 * {@link DeadlineScanner#scanAll()} 时发生，结果因而是确定的。示例任务在真实 MySQL 上验证键集续批「同一截止时刻、跨批边界」不重不漏
 * （coding-standards 8.3-8）。
 */
class DeadlineScannerManualRunIT extends IntegrationTestBase {

    private static final String TABLE = "it_deadline_manual";
    private static final LocalDateTime DEADLINE = LocalDateTime.parse("2026-11-21T15:05:12");

    @Autowired
    private DeadlineScanner scanner;

    @Autowired
    private SampleDeadlineJob job;

    @BeforeEach
    void setUp() {
        job.createTable();
        job.deleteAll();
    }

    @AfterEach
    void tearDown() {
        job.dropTable();
    }

    @Test
    @DisplayName("architecture.md 6.6 普通集成测试上下文中扫描器不周期运行，scanAll() 照常可用")
    void notRunningButScanAllWorks() {
        job.insert(1, DEADLINE);

        assertThat(scanner.isRunning()).isFalse();
        JobRunResult result = scanner.scanAll().getFirst();

        assertThat(result)
                .extracting(JobRunResult::job, JobRunResult::processed)
                .containsExactly("SAMPLE", 1);
        assertThat(job.status(1)).isEqualTo("DONE");
    }

    @Test
    @DisplayName("8.3-8 同一截止时刻 101 条跨批（100 + 1）一次 scanAll() 不重不漏")
    void sameDeadlineAcrossBatchBoundary() {
        LongStream.rangeClosed(1, 101).forEach(id -> job.insert(id, DEADLINE));
        job.insert(102, DEADLINE.plusDays(3650));

        JobRunResult result = scanner.scanAll().getFirst();

        Map<Long, Integer> counts = job.processCounts();
        assertThat(result)
                .extracting(JobRunResult::due, JobRunResult::processed, JobRunResult::skipped, JobRunResult::failed)
                .containsExactly(101, 101, 0, 0);
        LongStream.rangeClosed(1, 101)
                .forEach(id -> assertThat(counts.get(id))
                        .as("process count of id %d", id)
                        .isEqualTo(1));
        assertThat(counts.get(102L)).isZero();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SampleJobConfig {

        @Bean
        SampleDeadlineJob sampleDeadlineJob(JdbcTemplate jdbc, TransactionTemplate transactionTemplate) {
            return new SampleDeadlineJob(TABLE, "manual", jdbc, transactionTemplate, Duration.ZERO);
        }
    }
}
