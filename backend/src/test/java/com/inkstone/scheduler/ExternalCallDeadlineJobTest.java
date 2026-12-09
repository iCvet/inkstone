package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.scheduler.DeadlineJob.Outcome;
import com.inkstone.support.MutableClock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 「事务外调用 + 短事务复核」模板（architecture.md 3.5，coding-standards 5-10 ③）。 */
class ExternalCallDeadlineJobTest {

    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-21T15:05:12");

    private final List<String> calls = new ArrayList<>();

    @Test
    @DisplayName("coding-standards 5-10 ③ 先事务外调用外部能力，再按其结果短事务复核落库；外部调用时不在事务中")
    void callsExternalOutsideTransactionThenApplies() {
        SampleJob job = new SampleJob();

        Outcome outcome = job.process(42, NOW);

        assertThat(outcome).isEqualTo(Outcome.PROCESSED);
        assertThat(calls).containsExactly("external 42 inTx=false", "apply 42 result=UNPAID");
    }

    @Test
    @DisplayName("外部调用失败：本条计为失败，不进入落库；同批其他条目照常处理")
    void externalFailureSkipsApply() {
        SampleJob job = new SampleJob();
        job.failExternalFor = 2;
        MutableClock clock = MutableClock.at("2026-11-21T15:05:12");
        job.due = List.of(1L, 2L, 3L);

        JobRunResult result = new DeadlineScanner(List.of(job), clock).scanAll().getFirst();

        assertThat(calls)
                .doesNotContain("apply 2 result=UNPAID")
                .contains("apply 1 result=UNPAID", "apply 3 result=UNPAID");
        assertThat(result)
                .extracting(JobRunResult::processed, JobRunResult::failed)
                .containsExactly(2, 1);
    }

    @Test
    @DisplayName("在事务内调用即失败，不发起外部调用（持锁等待外部响应会放大锁持有时间）")
    void rejectsCallInsideTransaction() {
        SampleJob job = new SampleJob();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatThrownBy(() -> job.process(42, NOW))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("SAMPLE_EXTERNAL");
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        assertThat(calls).isEmpty();
    }

    private final class SampleJob extends ExternalCallDeadlineJob<String> {

        private List<Long> due = List.of();
        private long failExternalFor = -1;

        @Override
        public String name() {
            return "SAMPLE_EXTERNAL";
        }

        @Override
        public List<DueItem> findDue(LocalDateTime now, DueItem after, int limit) {
            return after == null ? due.stream().map(id -> new DueItem(id, now)).toList() : List.of();
        }

        @Override
        protected String callExternal(long id, LocalDateTime now) {
            calls.add("external " + id + " inTx=" + TransactionSynchronizationManager.isActualTransactionActive());
            if (id == failExternalFor) {
                throw new IllegalStateException("channel timeout");
            }
            return "UNPAID";
        }

        @Override
        protected Outcome applyInTransaction(long id, String externalResult, LocalDateTime now) {
            calls.add("apply " + id + " result=" + externalResult);
            return Outcome.PROCESSED;
        }
    }
}
