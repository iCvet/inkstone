package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.SmsCode;
import com.inkstone.account.domain.SmsPurpose;
import com.inkstone.account.mapper.SmsCodeMapper;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.mask.Masks;
import com.inkstone.common.time.Deadlines;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.sms.SmsDelivery;
import com.inkstone.integration.sms.SmsPort;
import com.inkstone.system.service.TechParamProperties;
import com.inkstone.system.service.TechParamService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 短信验证码的发送与校验（P-10、database.md 4.5，各端共用）。间隔与当日次数都按 {@code acc_sms_code} 行判定（同一手机号合计，不分用途），
 * 只有发送成功才写行，因此发送失败不计次数。
 */
@Service
public class SmsCodeService {

    private static final Logger log = LoggerFactory.getLogger(SmsCodeService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SmsCodeMapper mapper;
    private final SmsPort smsPort;
    private final SmsCodeHasher hasher;
    private final TechParamService techParams;
    private final Clock clock;

    /** 正在发送的手机号：间隔检查与写行之间隔着一次外部调用，同一手机号的并发请求在本实例内只放行一个。 */
    private final Set<String> sending = ConcurrentHashMap.newKeySet();

    SmsCodeService(
            SmsCodeMapper mapper, SmsPort smsPort, SmsCodeHasher hasher, TechParamService techParams, Clock clock) {
        this.mapper = mapper;
        this.smsPort = smsPort;
        this.hasher = hasher;
        this.techParams = techParams;
        this.clock = clock;
    }

    /**
     * 发送验证码；在事务之外调用（包含外部调用）。
     *
     * @throws BizException 10001 距上次发送不足间隔；10002 已达当日上限；10501 发送失败
     */
    public SentSmsCode send(String phone, SmsPurpose purpose) {
        TechParamProperties.SmsCode rule = techParams.smsCode();
        if (!sending.add(phone)) {
            throw tooFrequent(rule.resendInterval());
        }
        try {
            LocalDateTime now = LocalDateTime.now(clock);
            checkInterval(phone, rule.resendInterval(), now);
            checkDailyLimit(phone, rule.dailyLimit(), now.toLocalDate());

            String code = generate(rule.length());
            SmsDelivery delivery = deliver(phone, purpose, code);
            LocalDateTime expiresAt = now.plus(rule.ttl());
            mapper.insert(SmsCode.sent(phone, purpose, hasher.hash(phone, purpose, code), expiresAt, now));
            return new SentSmsCode(expiresAt, rule.resendInterval(), delivery.demoCode());
        } finally {
            sending.remove(phone);
        }
    }

    /**
     * 校验并使用验证码：只认该手机号该用途最近一次发送的一条，用过即失效。标记已用与调用方的写入在同一事务，调用方回滚时验证码仍可用。
     *
     * @return 拒绝原因：10003 没有发送过、已使用或不匹配；10004 匹配但已过期。通过时为空
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public Optional<ErrorCode> verifyAndUse(String phone, SmsPurpose purpose, String code) {
        SmsCode latest = latest(
                new LambdaQueryWrapper<SmsCode>().eq(SmsCode::getPhone, phone).eq(SmsCode::getPurpose, purpose));
        if (latest == null
                || latest.getUsedAt() != null
                || !hasher.matches(latest.getCodeHash(), phone, purpose, code)) {
            return Optional.of(ErrorCode.ACCOUNT_SMS_CODE_WRONG);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (Deadlines.isExpired(latest.getExpiresAt(), now)) {
            return Optional.of(ErrorCode.ACCOUNT_SMS_CODE_EXPIRED);
        }
        boolean isUsedByThisCall = mapper.update(new LambdaUpdateWrapper<SmsCode>()
                        .set(SmsCode::getUsedAt, now)
                        .set(SmsCode::getUpdatedAt, now)
                        .eq(SmsCode::getId, latest.getId())
                        .isNull(SmsCode::getUsedAt))
                == 1;
        return isUsedByThisCall ? Optional.empty() : Optional.of(ErrorCode.ACCOUNT_SMS_CODE_WRONG);
    }

    private void checkInterval(String phone, Duration interval, LocalDateTime now) {
        SmsCode last = latest(new LambdaQueryWrapper<SmsCode>().eq(SmsCode::getPhone, phone));
        if (last == null) {
            return;
        }
        LocalDateTime resendAt = last.getCreatedAt().plus(interval);
        if (!Deadlines.isExpired(resendAt, now)) {
            throw tooFrequent(Duration.between(now, resendAt));
        }
    }

    /** 当日次数按北京时间自然日计。 */
    private void checkDailyLimit(String phone, int dailyLimit, LocalDate today) {
        long sentToday = mapper.selectCount(new LambdaQueryWrapper<SmsCode>()
                .eq(SmsCode::getPhone, phone)
                .ge(SmsCode::getCreatedAt, today.atStartOfDay()));
        if (sentToday >= dailyLimit) {
            throw BizException.of(ErrorCode.ACCOUNT_SMS_DAILY_LIMIT);
        }
    }

    private SmsDelivery deliver(String phone, SmsPurpose purpose, String code) {
        try {
            return smsPort.sendVerifyCode(phone, code);
        } catch (ExternalServiceException e) {
            log.error("sms verify code send failed: phone={}, purpose={}", Masks.phone(phone), purpose, e);
            throw BizException.of(ErrorCode.ACCOUNT_SMS_SEND_FAILED);
        }
    }

    private SmsCode latest(LambdaQueryWrapper<SmsCode> condition) {
        return mapper.selectOne(condition
                .orderByDesc(SmsCode::getCreatedAt)
                .orderByDesc(SmsCode::getId)
                .last("LIMIT 1"));
    }

    private static BizException tooFrequent(Duration wait) {
        return BizException.of(ErrorCode.ACCOUNT_SMS_TOO_FREQUENT).with("retry_after_seconds", wait.toSeconds());
    }

    private static String generate(int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
