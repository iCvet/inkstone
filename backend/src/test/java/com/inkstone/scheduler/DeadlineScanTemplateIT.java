package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.DeadlineScanIntegrationTestBase;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 推进时钟后 ≤ 30 秒内完成处理（coding-standards 8.3-8、tasks.md T-008 DoD）：示例任务注册为 Bean，由上下文中真实的扫描器按 5 秒周期
 * 处理。到期业务任务按同一写法继承 {@link DeadlineScanIntegrationTestBase}；「同一截止时刻 101 条跨批」见
 * {@link DeadlineScannerManualRunIT}。
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(OutputCaptureExtension.class)
class DeadlineScanTemplateIT extends DeadlineScanIntegrationTestBase {

    private static final String TABLE = "it_deadline_template";

    @Autowired
    private SampleDeadlineJob job;

    @BeforeEach
    void setUp() {
        job.deleteAll();
    }

    @AfterAll
    void dropTable() {
        // 先停扫描器，再删表，避免周期运行在上下文关闭前取 ID 失败
        scanner.stop();
        job.dropTable();
    }

    @Test
    @DisplayName("architecture.md 6.6 模板上下文中扫描器周期自动运行")
    void scannerRunsPeriodicallyInTemplateContext() {
        assertThat(scanner.isRunning()).isTrue();
    }

    @Test
    @DisplayName("architecture.md 6.3 日志行含 5 个 MDC 字段、缺失为 -：扫描批次结果行为 [-] [-] [-] [任务名] [-]")
    void logLineCarriesJobMdcField(CapturedOutput output) {
        LocalDateTime deadline = LocalDateTime.now(clock).plusMinutes(30);
        job.insert(1, deadline);
        clock.setTo(deadline.toString());

        scanNow();

        assertThat(output.getOut())
                .containsPattern("INFO\\s+\\[[^\\]]+\\] \\[-\\] \\[-\\] \\[-\\] \\[SAMPLE\\] \\[-\\]"
                        + " com\\.inkstone\\.scheduler\\.DeadlineScanner - deadline job SAMPLE: due=1, processed=1");
    }

    @Test
    @DisplayName("NFR-018 截止时刻前 1 秒扫描不处理；推进到截止时刻后由 5 秒周期的扫描器在 30 秒内完成处理")
    void processedWithinThirtySecondsAfterClockReachesDeadline() {
        LocalDateTime deadline = LocalDateTime.now(clock).plusMinutes(30);
        job.insert(1, deadline);

        clock.setTo(deadline.minusSeconds(1).toString());
        scanNow();
        assertThat(job.status(1)).isEqualTo("PENDING");

        clock.advance(Duration.ofSeconds(1));
        awaitProcessedWithinWindow("sample item processed after deadline", () -> "DONE".equals(job.status(1)));
        assertThat(job.processCounts()).containsEntry(1L, 1);
    }

    @Test
    @DisplayName("API-404 run_jobs 口径：同步运行在返回前处理完全部到期条目（超过一批也在同一次调用内完成）")
    void scanNowDrainsAllDueItems() {
        LocalDateTime deadline = LocalDateTime.now(clock).plusMinutes(30);
        LongStream.rangeClosed(1, 250).forEach(id -> job.insert(id, deadline));

        clock.setTo(deadline.toString());
        scanNow();

        assertThat(job.processCounts())
                .hasSize(250)
                .allSatisfy((id, count) -> assertThat(count).isEqualTo(1));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SampleJobConfig {

        @Bean
        SampleDeadlineJob sampleDeadlineJob(JdbcTemplate jdbc, TransactionTemplate transactionTemplate) {
            SampleDeadlineJob job = new SampleDeadlineJob(TABLE, "template", jdbc, transactionTemplate, Duration.ZERO);
            job.createTable();
            return job;
        }
    }
}
