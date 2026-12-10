package com.inkstone.system.service;

import com.inkstone.system.domain.TechParamCode;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * 技术配置类参数 P-10～P-18 的读取（architecture.md 6.5）：取配置值；test profile 下 API-398 写入的进程内覆盖值优先（单实例前提，
 * api/system.md API-398），API-397 重置时清除。
 *
 * <p>覆盖值是一个正整数，按参数的主值解释：时长类为分钟（P-11 锁定时长、P-13、P-14、P-16），P-15 为轮数，P-17 为次数，P-18 为元。
 * P-10、P-12 含多个取值，覆盖值对应哪一项尚待设计澄清，目前只记录、不影响读数（开发说明「设计问题」）。
 */
@Service
@EnableConfigurationProperties(TechParamProperties.class)
public class TechParamService {

    private final TechParamProperties properties;
    private final Map<TechParamCode, Integer> overrides = new ConcurrentHashMap<>();

    public TechParamService(TechParamProperties properties) {
        this.properties = properties;
    }

    /** P-10 短信验证码（配置值）。 */
    public TechParamProperties.SmsCode smsCode() {
        return properties.smsCode();
    }

    /** P-11 连续失败多少次锁定（配置值）。 */
    public int loginMaxFailures() {
        return properties.loginLock().maxFailures();
    }

    /** P-11 锁定时长。 */
    public Duration loginLockDuration() {
        return minutesOr(TechParamCode.P11, properties.loginLock().lockDuration());
    }

    /** P-12 导购输入与限流（配置值）。 */
    public TechParamProperties.GuideLimit guideLimit() {
        return properties.guideLimit();
    }

    /** P-13 导购响应超时。 */
    public Duration guideTimeout() {
        return minutesOr(TechParamCode.P13, properties.guideTimeout());
    }

    /** P-14 知识库变更生效时延上限。 */
    public Duration kbRefreshDelay() {
        return minutesOr(TechParamCode.P14, properties.kbRefreshDelay());
    }

    /** P-15 转人工时附带的 AI 对话轮数。 */
    public int handoffRounds() {
        return override(TechParamCode.P15).orElse(properties.handoffRounds());
    }

    /** P-16 客服会话无消息自动结束。 */
    public Duration csIdleTimeout() {
        return minutesOr(TechParamCode.P16, properties.csIdleTimeout());
    }

    /** P-17 同一订单商品的售后申请次数上限。 */
    public int aftersaleApplyLimit() {
        return override(TechParamCode.P17).orElse(properties.aftersaleApplyLimit());
    }

    /** P-18 大模型月度调用预算上限（元）。 */
    public BigDecimal llmMonthlyBudget() {
        return override(TechParamCode.P18).map(BigDecimal::valueOf).orElse(properties.llmMonthlyBudget());
    }

    /** 写入进程内覆盖值（只由 test profile 的 API-398 调用）。 */
    public void override(TechParamCode code, int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("override must be positive");
        }
        overrides.put(code, value);
    }

    /** 当前覆盖值；未覆盖时为空。 */
    public Optional<Integer> override(TechParamCode code) {
        return Optional.ofNullable(overrides.get(code));
    }

    /** 清除全部覆盖值，恢复配置值（API-397 第 5 步）。 */
    public void clearOverrides() {
        overrides.clear();
    }

    private Duration minutesOr(TechParamCode code, Duration configured) {
        return override(code).map(Duration::ofMinutes).orElse(configured);
    }
}
