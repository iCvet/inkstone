package com.inkstone.system.service;

import com.inkstone.system.domain.TechParamOverride;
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
 * <p>覆盖按 {@link TechParamOverride} 逐项生效，单位取该项在 PRD 4.3 中的自然单位：P-10 有效期（分钟）/ 重发间隔（秒）/ 日上限（次）、
 * P-11 锁定时长（分钟）/ 失败次数、P-13（秒）、P-14 与 P-16（分钟）、P-15（轮）、P-17（次）。P-12、P-18 只经 API-400 调整，P-10 位数
 * 不可覆盖。
 */
@Service
@EnableConfigurationProperties(TechParamProperties.class)
public class TechParamService {

    private final TechParamProperties properties;
    private final Map<TechParamOverride, Integer> overrides = new ConcurrentHashMap<>();

    public TechParamService(TechParamProperties properties) {
        this.properties = properties;
    }

    /** P-10 短信验证码（有效期、重发间隔、日上限可被覆盖；位数取配置值）。 */
    public TechParamProperties.SmsCode smsCode() {
        TechParamProperties.SmsCode configured = properties.smsCode();
        return new TechParamProperties.SmsCode(
                configured.length(),
                durationOr(TechParamOverride.P10_TTL, configured.ttl()),
                durationOr(TechParamOverride.P10_RESEND_INTERVAL, configured.resendInterval()),
                override(TechParamOverride.P10_DAILY_LIMIT).orElse(configured.dailyLimit()));
    }

    /** P-11 连续失败多少次锁定。 */
    public int loginMaxFailures() {
        return override(TechParamOverride.P11_MAX_FAILURES)
                .orElse(properties.loginLock().maxFailures());
    }

    /** P-11 锁定时长。 */
    public Duration loginLockDuration() {
        return durationOr(
                TechParamOverride.P11_LOCK_DURATION, properties.loginLock().lockDuration());
    }

    /** P-12 导购输入与限流（配置值；运行时调整经 API-400，T-055）。 */
    public TechParamProperties.GuideLimit guideLimit() {
        return properties.guideLimit();
    }

    /** P-13 导购响应超时。 */
    public Duration guideTimeout() {
        return durationOr(TechParamOverride.P13, properties.guideTimeout());
    }

    /** P-14 知识库变更生效时延上限。 */
    public Duration kbRefreshDelay() {
        return durationOr(TechParamOverride.P14, properties.kbRefreshDelay());
    }

    /** P-15 转人工时附带的 AI 对话轮数。 */
    public int handoffRounds() {
        return override(TechParamOverride.P15).orElse(properties.handoffRounds());
    }

    /** P-16 客服会话无消息自动结束。 */
    public Duration csIdleTimeout() {
        return durationOr(TechParamOverride.P16, properties.csIdleTimeout());
    }

    /** P-17 同一订单商品的售后申请次数上限。 */
    public int aftersaleApplyLimit() {
        return override(TechParamOverride.P17).orElse(properties.aftersaleApplyLimit());
    }

    /** P-18 大模型月度调用预算上限（元；配置值，运行时调整经 API-400，T-055）。 */
    public BigDecimal llmMonthlyBudget() {
        return properties.llmMonthlyBudget();
    }

    /** 写入进程内覆盖值（只由 test profile 的 API-398 调用），按该项的单位解释。 */
    public void override(TechParamOverride item, int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("override must be positive");
        }
        overrides.put(item, value);
    }

    /** 当前覆盖值；未覆盖时为空。 */
    public Optional<Integer> override(TechParamOverride item) {
        return Optional.ofNullable(overrides.get(item));
    }

    /** 清除全部覆盖值，恢复配置值（API-397 第 5 步）。 */
    public void clearOverrides() {
        overrides.clear();
    }

    private Duration durationOr(TechParamOverride item, Duration configured) {
        return override(item).map(value -> Duration.of(value, item.unit())).orElse(configured);
    }
}
