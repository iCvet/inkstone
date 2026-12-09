package com.inkstone.common.id;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.error.DuplicateKeys;
import com.inkstone.common.redis.LocalSequenceCounter;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.redis.SequenceCounter;
import com.inkstone.support.MutableClock;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;

class BizNoGeneratorTest {

    private final MutableClock clock = MutableClock.at("2026-11-21T14:35:12");
    private final List<String> counterKeys = new ArrayList<>();
    private final LocalSequenceCounter local = new LocalSequenceCounter();
    private final SequenceCounter counter = (key, delta, ttl) -> {
        counterKeys.add(key + "|" + ttl);
        return local.incrementBy(key, delta, ttl);
    };
    private final List<Long> sleeps = new ArrayList<>();
    private final BizNoGenerator generator = new BizNoGenerator(counter, new RedisKeys("test"), clock, millis -> {
        sleeps.add(millis);
        clock.advance(Duration.ofSeconds(1));
    });

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "ORDER, 2026112114351201",
        "PAYMENT, ZF2026112114351201",
        "AFTERSALE, SH2026112114351201",
        "SETTLEMENT_RECORD, JS2026112114351201",
        "SETTLEMENT_BATCH, PC2026112114351201",
        "RETURN_BACK, TH2026112114351201",
        "REFUND, TK2026112114351201"
    })
    @DisplayName("database.md 第 6 节 前缀 + 14 位北京时刻 + 2 位序号；订单号无前缀")
    void formatsByType(BizNoType type, String expected) {
        assertThat(generator.next(type)).isEqualTo(expected);
    }

    @Test
    @DisplayName("ADR-014 序号按「类型 + 秒」递增，计数键 ink:{env}:bizno:{前缀}:{秒}，5 秒过期")
    void incrementsPerTypeAndSecond() {
        assertThat(generator.next(BizNoType.AFTERSALE)).isEqualTo("SH2026112114351201");
        assertThat(generator.next(BizNoType.AFTERSALE)).isEqualTo("SH2026112114351202");
        assertThat(generator.next(BizNoType.PAYMENT)).isEqualTo("ZF2026112114351201");
        clock.advance(Duration.ofSeconds(1));
        assertThat(generator.next(BizNoType.AFTERSALE)).isEqualTo("SH2026112114351301");

        assertThat(counterKeys).first().isEqualTo("ink:test:bizno:SH:20261121143512|PT5S");
        assertThat(generator.next(BizNoType.ORDER)).isEqualTo("2026112114351301");
        assertThat(counterKeys).last().isEqualTo("ink:test:bizno:ORDER:20261121143513|PT5S");
    }

    @Test
    @DisplayName("database.md 第 6 节 拆单 / 多批次：同一时刻连续序号")
    void issuesConsecutiveBatch() {
        generator.next(BizNoType.ORDER);
        assertThat(generator.next(BizNoType.ORDER, 3))
                .containsExactly("2026112114351202", "2026112114351203", "2026112114351204");
        assertThatThrownBy(() -> generator.next(BizNoType.ORDER, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> generator.next(BizNoType.ORDER, 100)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ADR-014 同一秒 99 个用尽时等到下一秒再发")
    void waitsForNextSecondWhenExhausted() {
        List<String> numbers = generator.next(BizNoType.PAYMENT, 99);
        assertThat(numbers).last().isEqualTo("ZF2026112114351299");
        assertThat(sleeps).isEmpty();

        assertThat(generator.next(BizNoType.PAYMENT)).isEqualTo("ZF2026112114351301");
        assertThat(sleeps)
                .singleElement()
                .satisfies(millis -> assertThat(millis).isBetween(1L, 1000L));
    }

    @Test
    @DisplayName("时钟不前进（冻结的测试时钟）时序号用尽不会无限等待")
    void failsWhenClockDoesNotAdvance() {
        BizNoGenerator frozen = new BizNoGenerator(counter, new RedisKeys("test"), clock, millis -> {});
        frozen.next(BizNoType.PAYMENT, 99);
        assertThatThrownBy(() -> frozen.next(BizNoType.PAYMENT)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("ADR-014 编号列唯一索引冲突时换下一个序号重试；超过次数抛出最后一次冲突")
    void retriesOnBizNoDuplicate() {
        List<String> tried = new ArrayList<>();
        String inserted = generator.insertWithRetry(BizNoType.ORDER, INDEX, no -> {
            tried.add(no);
            if (tried.size() < 3) {
                throw duplicate(no, "trd_order." + INDEX);
            }
            return no;
        });
        assertThat(tried).containsExactly("2026112114351201", "2026112114351202", "2026112114351203");
        assertThat(inserted).isEqualTo("2026112114351203");

        AtomicInteger attempts = new AtomicInteger();
        assertThatThrownBy(() -> generator.insertWithRetry(BizNoType.ORDER, INDEX, no -> {
                    attempts.incrementAndGet();
                    throw duplicate(no, INDEX);
                }))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(attempts).hasValue(BizNoGenerator.MAX_INSERT_ATTEMPTS);
    }

    @Test
    @DisplayName("CR-T-006 问题 4 撞上业务唯一约束（非编号索引）立即抛出，不换号重试")
    void doesNotRetryOnOtherUniqueConstraints() {
        AtomicInteger attempts = new AtomicInteger();
        DuplicateKeyException business = duplicate("1-7", "as_aftersale.uk_as_aftersale_active_item");
        assertThatThrownBy(() -> generator.insertWithRetry(BizNoType.AFTERSALE, "uk_as_aftersale_aftersale_no", no -> {
                    attempts.incrementAndGet();
                    throw business;
                }))
                .isSameAs(business);
        assertThat(attempts).hasValue(1);
        assertThatThrownBy(() -> generator.insertWithRetry(BizNoType.ORDER, " ", no -> no))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CR-T-006 建议 17 只按最后一个 for key ' 之后的索引名精确比较：冲突值中含编号索引名时不误判为编号冲突")
    void matchesIndexNameOnly() {
        assertThat(DuplicateKeys.isOnIndex(duplicate("x", "trd_order." + INDEX), INDEX))
                .isTrue();
        assertThat(DuplicateKeys.isOnIndex(duplicate("x", INDEX), INDEX)).isTrue();
        assertThat(DuplicateKeys.isOnIndex(duplicate("x", "trd_order.x" + INDEX), INDEX))
                .isFalse();
        assertThat(DuplicateKeys.isOnIndex(duplicate("x", INDEX + "_v2"), INDEX))
                .isFalse();

        String crafted = "a.uk_trd_order_order_no' for key 'trd_order.uk_trd_order_order_no";
        DuplicateKeyException business = duplicate(crafted, "trd_order.uk_trd_order_buyer_note");
        assertThat(DuplicateKeys.isOnIndex(business, INDEX)).isFalse();

        AtomicInteger attempts = new AtomicInteger();
        assertThatThrownBy(() -> generator.insertWithRetry(BizNoType.ORDER, INDEX, no -> {
                    attempts.incrementAndGet();
                    throw business;
                }))
                .isSameAs(business);
        assertThat(attempts).hasValue(1);

        DuplicateKeyException noMessage = new DuplicateKeyException("insert failed");
        assertThat(DuplicateKeys.isOnIndex(noMessage, INDEX)).isFalse();
    }

    private static final String INDEX = "uk_trd_order_order_no";

    /** 与 MySQL 8 的冲突信息同格式。 */
    private static DuplicateKeyException duplicate(String value, String key) {
        return new DuplicateKeyException(
                "insert failed",
                new SQLIntegrityConstraintViolationException("Duplicate entry '" + value + "' for key '" + key + "'"));
    }
}
