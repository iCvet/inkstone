package com.inkstone.common.id;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.support.IntegrationTestBase;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

/** {@link BizNoGenerator#insertWithRetry} 按真实 MySQL 的冲突信息区分编号索引与业务唯一约束（CR-T-006 问题 4）。 */
class BizNoGeneratorIT extends IntegrationTestBase {

    private static final String TABLE = "it_bizno_retry";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private BizNoGenerator generator;

    @BeforeEach
    void createTable() {
        jdbc.execute("DROP TABLE IF EXISTS " + TABLE);
        jdbc.execute("CREATE TABLE " + TABLE + " (biz_no VARCHAR(20) NOT NULL, biz_key VARCHAR(20) NOT NULL,"
                + " UNIQUE KEY uk_it_bizno_retry_biz_no (biz_no), UNIQUE KEY uk_it_bizno_retry_biz_key (biz_key))");
    }

    @AfterEach
    void dropTable() {
        jdbc.execute("DROP TABLE IF EXISTS " + TABLE);
    }

    @Test
    @DisplayName("ADR-014 编号已被占用时换下一个号插入成功；业务唯一约束冲突只尝试一次即抛出")
    void retriesOnlyOnBizNoIndex() {
        jdbc.update("INSERT INTO " + TABLE + " VALUES ('PC0000000000000001', 'k0')");
        AtomicInteger tries = new AtomicInteger();
        String inserted = generator.insertWithRetry(BizNoType.SETTLEMENT_BATCH, "uk_it_bizno_retry_biz_no", no -> {
            // 第一次模拟「发出的号已被其他实例占用」：插入已存在的编号，撞上编号唯一索引
            String value = tries.incrementAndGet() == 1 ? "PC0000000000000001" : no;
            jdbc.update("INSERT INTO " + TABLE + " VALUES (?, ?)", value, "k1");
            return value;
        });
        assertThat(tries).hasValue(2);
        assertThat(inserted).matches("PC\\d{16}").isNotEqualTo("PC0000000000000001");

        AtomicInteger attempts = new AtomicInteger();
        assertThatThrownBy(() ->
                        generator.insertWithRetry(BizNoType.SETTLEMENT_BATCH, "uk_it_bizno_retry_biz_no", no -> {
                            attempts.incrementAndGet();
                            return jdbc.update("INSERT INTO " + TABLE + " VALUES (?, 'k1')", no);
                        }))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uk_it_bizno_retry_biz_key");
        assertThat(attempts).hasValue(1);
    }
}
