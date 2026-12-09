package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class ConsumerIdempotencyTest {

    private static final String INDEX = "uk_msg_notice_event_id_receiver_type_receiver_id";

    @Test
    @DisplayName("coding-standards 7.3-4 首次插入返回 true；同一业务唯一键重复插入返回 false、不抛异常")
    void duplicateOnBusinessKeyIsIgnored() {
        AtomicInteger inserts = new AtomicInteger();

        assertThat(ConsumerIdempotency.insertOnce(INDEX, inserts::incrementAndGet))
                .isTrue();
        assertThat(ConsumerIdempotency.insertOnce(INDEX, () -> {
                    throw duplicate("msg_notice." + INDEX);
                }))
                .isFalse();
        assertThat(inserts).hasValue(1);
    }

    @Test
    @DisplayName("撞上其他唯一约束的冲突原样抛出；未给索引名时拒绝")
    void otherDuplicatesPropagate() {
        DuplicateKeyException other = duplicate("msg_notice.uk_msg_notice_other");
        assertThatThrownBy(() -> ConsumerIdempotency.insertOnce(INDEX, () -> {
                    throw other;
                }))
                .isSameAs(other);
        assertThatThrownBy(() -> ConsumerIdempotency.insertOnce(" ", () -> {}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** 与 MySQL 8 的冲突信息同格式。 */
    private static DuplicateKeyException duplicate(String key) {
        return new DuplicateKeyException(
                "insert failed",
                new SQLIntegrityConstraintViolationException("Duplicate entry 'e-BUYER-1' for key '" + key + "'"));
    }
}
