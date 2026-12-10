package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.redis.RedisKeys;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.system.domain.ParamCode;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

/** 业务参数在真实 MySQL + Redis 上的读取与缓存，以及技术配置的绑定（application.yml）。 */
class ParamServiceIT extends IntegrationTestBase {

    @Autowired
    private ParamService paramService;

    @Autowired
    private TechParamService techParamService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private RedisKeys redisKeys;

    @AfterEach
    void restoreSeed() {
        jdbcTemplate.update("UPDATE sys_param SET param_value = 30 WHERE code = 'P-01'");
        paramService.evictCache();
    }

    @Test
    @DisplayName("database.md 8.2 种子默认值：P-01 30 分钟、P-02 10 天、P-08 5%、P-09 5 笔；读后写入带过期时间的 Redis 缓存")
    void readsSeedValuesAndCaches() {
        paramService.evictCache();

        assertThat(paramService.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(30));
        assertThat(paramService.getDuration(ParamCode.P02)).isEqualTo(Duration.ofDays(10));
        assertThat(paramService.getCommissionRate()).isEqualByComparingTo(new BigDecimal("5.00"));
        assertThat(paramService.getPendingOrderLimit()).isEqualTo(5);

        String key = redisKeys.key("system", "param", "all");
        assertThat(redis.opsForValue().get(key)).contains("\"P-08\":\"5.00\"");
        assertThat(redis.getExpire(key)).isPositive().isLessThanOrEqualTo(ParamService.CACHE_TTL.toSeconds());
    }

    @Test
    @DisplayName("REQ-038 规则 2 参数修改后删除缓存，之后新开始的计时读到新值")
    void evictionExposesNewValue() {
        assertThat(paramService.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(30));
        jdbcTemplate.update("UPDATE sys_param SET param_value = 15 WHERE code = 'P-01'");

        assertThat(paramService.getDuration(ParamCode.P01)).as("删除缓存前仍是缓存值").isEqualTo(Duration.ofMinutes(30));
        paramService.evictCache();
        assertThat(paramService.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    @DisplayName("PRD 4.3 技术配置 P-10～P-18 从 application.yml 绑定（测试环境 P-18 = 100 元 / 月）")
    void bindsTechParams() {
        assertThat(techParamService.smsCode().length()).isEqualTo(6);
        assertThat(techParamService.smsCode().ttl()).isEqualTo(Duration.ofMinutes(5));
        assertThat(techParamService.smsCode().resendInterval()).isEqualTo(Duration.ofSeconds(60));
        assertThat(techParamService.loginLockDuration()).isEqualTo(Duration.ofMinutes(15));
        assertThat(techParamService.guideLimit().ipPerMinute()).isEqualTo(30);
        assertThat(techParamService.guideTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(techParamService.handoffRounds()).isEqualTo(20);
        assertThat(techParamService.aftersaleApplyLimit()).isEqualTo(3);
        assertThat(techParamService.llmMonthlyBudget()).isEqualByComparingTo("100");
    }
}
