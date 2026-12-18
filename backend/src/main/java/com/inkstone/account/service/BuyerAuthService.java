package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.account.domain.Buyer;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.SmsPurpose;
import com.inkstone.account.mapper.BuyerMapper;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** 买家验证码登录（REQ-001，API-001 / 002）。 */
@Service
public class BuyerAuthService {

    /** 会话绝对有效期（REQ-001 规则 7、architecture.md 6.1）。 */
    private static final Duration SESSION_VALIDITY = Duration.ofHours(24);

    /** 勾选「7 天内免登录」时的绝对有效期。 */
    private static final Duration REMEMBERED_SESSION_VALIDITY = Duration.ofDays(7);

    private static final Logger log = LoggerFactory.getLogger(BuyerAuthService.class);

    private final SmsCodeService smsCodeService;
    private final LoginGuardService loginGuardService;
    private final SessionService sessionService;
    private final BuyerMapper buyerMapper;
    private final Clock clock;

    public BuyerAuthService(
            SmsCodeService smsCodeService,
            LoginGuardService loginGuardService,
            SessionService sessionService,
            BuyerMapper buyerMapper,
            Clock clock) {
        this.smsCodeService = smsCodeService;
        this.loginGuardService = loginGuardService;
        this.sessionService = sessionService;
        this.buyerMapper = buyerMapper;
        this.clock = clock;
    }

    /** 获取验证码；登录锁定期间仍可获取并计入当日次数。目前只支持登录用途，设置 / 重置密码用途由 T-061 加入。 */
    public SentSmsCode sendSmsCode(String phone, SmsPurpose purpose) {
        if (purpose != SmsPurpose.BUYER_LOGIN) {
            throw BizException.invalidField("purpose", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        return smsCodeService.send(phone, purpose);
    }

    /**
     * 验证码登录，手机号未注册时自动注册。校验顺序与失败计数见 API-002：任何一步失败都不建账号、不建会话、不消费验证码。
     *
     * @throws BizException 10003 / 10004 验证码错误 / 过期（计失败）；10005 未注册且未同意协议（不计失败）；10006 已锁定
     */
    public BuyerLogin loginBySms(String phone, String code, boolean hasAgreedTerms, boolean isRemember) {
        BuyerLogin login = loginGuardService.attempt(OperatorType.BUYER, phone, () -> {
            Optional<ErrorCode> rejection = smsCodeService.verifyAndUse(phone, SmsPurpose.BUYER_LOGIN, code);
            if (rejection.isPresent()) {
                return new CredentialCheck.Failed<>(rejection.get());
            }
            Buyer existing = buyerMapper.selectOne(new LambdaQueryWrapper<Buyer>().eq(Buyer::getPhone, phone));
            if (existing == null && !hasAgreedTerms) {
                throw BizException.of(ErrorCode.ACCOUNT_AGREEMENT_REQUIRED);
            }
            Buyer buyer = existing == null ? register(phone) : existing;
            OpenedSession session = sessionService.open(
                    OperatorType.BUYER,
                    buyer.getId(),
                    LoginMethod.SMS,
                    isRemember,
                    isRemember ? REMEMBERED_SESSION_VALIDITY : SESSION_VALIDITY,
                    null);
            return new CredentialCheck.Passed<>(new BuyerLogin(buyer, existing == null, session));
        });
        log.info("buyer logged in: buyerId={}, isNewBuyer={}", login.buyer().getId(), login.isNewBuyer());
        return login;
    }

    private Buyer register(String phone) {
        Buyer buyer = Buyer.register(phone, LocalDateTime.now(clock));
        buyerMapper.insert(buyer);
        return buyer;
    }
}
