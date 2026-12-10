package com.inkstone.system.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 技术配置类参数 P-10～P-18（PRD 4.3、database.md 5.16、architecture.md 6.5）：{@code inkstone.params.*}，缺省值写在
 * {@code application.yml}，按环境在 {@code application-<profile>.yml} 覆盖（P-18：演示 200 元 / 月、测试 100 元 / 月）。启动时校验，
 * 缺失或非法即启动失败。属性名、单位与各环境取值登记在 architecture.md 6.5「技术配置属性」（均不经环境变量）。运营后台只读展示；test profile
 * 可经 API-398 在进程内覆盖（见 {@link TechParamService}）。
 *
 * @param smsCode P-10 短信验证码
 * @param loginLock P-11 登录失败锁定
 * @param guideLimit P-12 导购输入与限流
 * @param guideTimeout P-13 导购响应超时
 * @param kbRefreshDelay P-14 知识库变更生效时延上限
 * @param handoffRounds P-15 转人工时附带的 AI 对话轮数
 * @param csIdleTimeout P-16 客服会话无消息自动结束
 * @param aftersaleApplyLimit P-17 同一订单商品的售后申请次数上限
 * @param llmMonthlyBudget P-18 大模型月度调用预算上限（元）
 */
@Validated
@ConfigurationProperties("inkstone.params")
public record TechParamProperties(
        @NotNull @Valid SmsCode smsCode,
        @NotNull @Valid LoginLock loginLock,
        @NotNull @Valid GuideLimit guideLimit,
        @NotNull Duration guideTimeout,
        @NotNull Duration kbRefreshDelay,
        @NotNull @Positive Integer handoffRounds,
        @NotNull Duration csIdleTimeout,
        @NotNull @Positive Integer aftersaleApplyLimit,
        @NotNull @DecimalMin("0") BigDecimal llmMonthlyBudget) {

    /**
     * P-10 短信验证码。
     *
     * @param length 位数（数字）
     * @param ttl 有效期
     * @param resendInterval 重发间隔
     * @param dailyLimit 每个手机号每天最多发送次数
     */
    public record SmsCode(
            @NotNull @Positive Integer length,
            @NotNull Duration ttl,
            @NotNull Duration resendInterval,
            @NotNull @Positive Integer dailyLimit) {}

    /**
     * P-11 登录失败锁定。
     *
     * @param maxFailures 连续失败多少次锁定
     * @param lockDuration 锁定时长
     */
    public record LoginLock(
            @NotNull @Positive Integer maxFailures, @NotNull Duration lockDuration) {}

    /**
     * P-12 导购输入与限流（IP 与全站上限按环境配置）。
     *
     * @param maxQuestionLength 单条提问最多字数（码点）
     * @param userPerMinute 每个用户（游客按浏览器会话）每分钟最多条数
     * @param ipPerMinute 每个 IP 每分钟最多条数
     * @param sitePerMinute 全站每分钟最多条数
     */
    public record GuideLimit(
            @NotNull @Positive Integer maxQuestionLength,
            @NotNull @Positive Integer userPerMinute,
            @NotNull @Positive Integer ipPerMinute,
            @NotNull @Positive Integer sitePerMinute) {}
}
