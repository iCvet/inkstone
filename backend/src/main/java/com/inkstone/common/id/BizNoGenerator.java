package com.inkstone.common.id;

import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.redis.SequenceCounter;
import com.inkstone.common.time.BeijingTime;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * 业务编号（ADR-014、database.md 第 6 节）：前缀 + 14 位时刻（{@code yyyyMMddHHmmss}，北京时间，取注入的 {@link Clock}）+ 2 位序号
 * （01–99）。序号按「类型 + 秒」全平台递增（{@link SequenceCounter}，键 5 秒过期）；同一秒用尽时等到下一秒再发。Redis 不可用时
 * 降级为进程内计数，可能与其他实例重号，由数据库唯一约束兜底：插入经 {@link #insertWithRetry} 在冲突时换号重试。
 */
@Component
public class BizNoGenerator {

    /** 每秒最大序号。 */
    public static final int MAX_SEQUENCE = 99;

    /** 唯一约束冲突时最多尝试次数（含首次）。 */
    static final int MAX_INSERT_ATTEMPTS = 5;

    private static final Logger log = LoggerFactory.getLogger(BizNoGenerator.class);
    private static final Duration COUNTER_TTL = Duration.ofSeconds(5);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 序号用尽后等待下一秒的最多次数；时钟不前进（如冻结的测试时钟）时据此失败而不是无限等待。 */
    private static final int MAX_WAITS = 3;

    private final SequenceCounter counter;
    private final RedisKeys keys;
    private final Clock clock;
    private final Sleeper sleeper;

    @Autowired
    public BizNoGenerator(SequenceCounter counter, RedisKeys keys, Clock clock) {
        this(counter, keys, clock, Thread::sleep);
    }

    BizNoGenerator(SequenceCounter counter, RedisKeys keys, Clock clock, Sleeper sleeper) {
        this.counter = counter;
        this.keys = keys;
        this.clock = clock;
        this.sleeper = sleeper;
    }

    /** 发一个编号。 */
    public String next(BizNoType type) {
        return next(type, 1).get(0);
    }

    /**
     * 在同一时刻发 {@code count} 个连续序号的编号（拆单、同一次执行的多个结算批次，database.md 第 6 节）。
     *
     * @param count 1–99
     */
    public List<String> next(BizNoType type, int count) {
        if (count < 1 || count > MAX_SEQUENCE) {
            throw new IllegalArgumentException("count must be 1.." + MAX_SEQUENCE);
        }
        for (int attempt = 0; attempt <= MAX_WAITS; attempt++) {
            String stamp =
                    LocalDateTime.ofInstant(clock.instant(), BeijingTime.ZONE).format(STAMP);
            long last = counter.incrementBy(keys.key("bizno", type.keyToken(), stamp), count, COUNTER_TTL);
            if (last <= MAX_SEQUENCE) {
                List<String> numbers = new ArrayList<>(count);
                for (long seq = last - count + 1; seq <= last; seq++) {
                    numbers.add(type.prefix() + stamp + String.format("%02d", seq));
                }
                return numbers;
            }
            sleepUntilNextSecond();
        }
        throw new IllegalStateException("biz no sequence exhausted for " + type + " and clock did not advance");
    }

    /**
     * 发号并插入；只有插入因<b>编号列的唯一索引</b>冲突失败时才换下一个号重试，最多 {@value #MAX_INSERT_ATTEMPTS} 次。撞上其他唯一约束
     * （业务约束，如同一订单商品只能有 1 个进行中售后）的 {@link DuplicateKeyException} 立即原样抛出，由业务方按「已存在」处理
     * （CR-T-006 问题 4）。判断依据是 MySQL 冲突信息中的索引名（{@code Duplicate entry '…' for key '表.索引名'}）。
     * {@code insert} 应只执行一条插入（同一事务内重试前一次失败的插入不留数据）。不适用于 TK（退款请求号只建普通索引）。
     *
     * @param uniqueIndex 编号列唯一索引名（schema.sql，如 {@code uk_trd_order_order_no}）
     * @param insert 以编号执行插入，返回插入结果
     */
    public <T> T insertWithRetry(BizNoType type, String uniqueIndex, Function<String, T> insert) {
        if (uniqueIndex == null || uniqueIndex.isBlank()) {
            throw new IllegalArgumentException("uniqueIndex is required");
        }
        DuplicateKeyException last = null;
        for (int attempt = 1; attempt <= MAX_INSERT_ATTEMPTS; attempt++) {
            String no = next(type);
            try {
                return insert.apply(no);
            } catch (DuplicateKeyException e) {
                if (!isOnIndex(e, uniqueIndex)) {
                    throw e;
                }
                log.warn("biz no {} already used, retrying with next sequence (attempt {})", no, attempt);
                last = e;
            }
        }
        throw last;
    }

    /**
     * MySQL 8 的冲突信息为 {@code Duplicate entry '<值>' for key 'trd_order.uk_trd_order_order_no'}（8.0.19 起带表名），也兼容不带表名的
     * 写法。冲突的值可能来自用户输入，因此只取<b>最后一个</b> {@code for key '} 之后、结尾 {@code '} 之前的索引名精确比较
     * （CR-T-006 建议 17），值中含索引名时不误判。
     */
    static boolean isOnIndex(DuplicateKeyException e, String uniqueIndex) {
        String message = e.getMostSpecificCause().getMessage();
        if (message == null) {
            return false;
        }
        String marker = "for key '";
        int start = message.lastIndexOf(marker);
        int end = message.lastIndexOf('\'');
        if (start < 0 || end < start + marker.length()) {
            return false;
        }
        String index = message.substring(start + marker.length(), end);
        return index.equals(uniqueIndex) || index.endsWith("." + uniqueIndex);
    }

    private void sleepUntilNextSecond() {
        long millis = 1000 - clock.millis() % 1000;
        try {
            sleeper.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for next second", e);
        }
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }
}
