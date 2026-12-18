package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.SmsPurpose;
import com.inkstone.account.mapper.MerchantMapper;
import com.inkstone.account.port.MerchantShopReader;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.common.text.CodePoints;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 商家 / 入驻申请人登录（REQ-002，API-017～019、021）。短信为模拟实现（{@code inkstone.sms.provider=mock}）时商家后台只允许密码登录
 * （REQ-002 规则 1、AC5），申请账号注册的验证码不受此限。
 */
@Service
public class MerchantAuthService {

    /** 模拟短信适配器（architecture.md 3.4）。 */
    static final String MOCK_SMS_PROVIDER = "mock";

    private static final Pattern PHONE = Pattern.compile("1\\d{10}");

    private static final Logger log = LoggerFactory.getLogger(MerchantAuthService.class);

    private final SmsCodeService smsCodeService;
    private final LoginGuardService loginGuardService;
    private final SessionService sessionService;
    private final MerchantMapper merchantMapper;
    private final PasswordHasher passwordHasher;
    private final MerchantShopReader merchantShopReader;
    private final boolean isSmsLoginEnabled;

    MerchantAuthService(
            SmsCodeService smsCodeService,
            LoginGuardService loginGuardService,
            SessionService sessionService,
            MerchantMapper merchantMapper,
            PasswordHasher passwordHasher,
            MerchantShopReader merchantShopReader,
            @Value("${inkstone.sms.provider}") String smsProvider) {
        this.smsCodeService = smsCodeService;
        this.loginGuardService = loginGuardService;
        this.sessionService = sessionService;
        this.merchantMapper = merchantMapper;
        this.passwordHasher = passwordHasher;
        this.merchantShopReader = merchantShopReader;
        this.isSmsLoginEnabled = !MOCK_SMS_PROVIDER.equals(smsProvider);
    }

    /** 是否允许验证码登录：真实短信环境才允许。 */
    public boolean isSmsLoginEnabled() {
        return isSmsLoginEnabled;
    }

    /** API-017 可用的登录方式。 */
    public List<LoginMethod> loginMethods() {
        return isSmsLoginEnabled ? List.of(LoginMethod.PASSWORD, LoginMethod.SMS) : List.of(LoginMethod.PASSWORD);
    }

    /**
     * API-018 获取验证码：用途只能是商家登录或申请账号注册；模拟短信环境下商家登录用途不发送、不计次数。
     *
     * @throws BizException 40001 用途不在白名单；10011 模拟短信环境获取登录验证码；10001 / 10002 / 10501 同 API-001
     */
    public SentSmsCode sendSmsCode(String phone, SmsPurpose purpose) {
        if (purpose != SmsPurpose.MERCHANT_LOGIN && purpose != SmsPurpose.MERCHANT_REGISTER) {
            throw BizException.invalidField("purpose", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        if (purpose == SmsPurpose.MERCHANT_LOGIN && !isSmsLoginEnabled) {
            throw BizException.of(ErrorCode.ACCOUNT_SMS_LOGIN_UNSUPPORTED);
        }
        return smsCodeService.send(phone, purpose);
    }

    /**
     * API-019 登录。校验顺序与失败计数见 API-019：验证码登录在模拟短信环境直接拒绝、不计失败；之后的每种失败都计 1 次。店铺已冻结照常登录。
     *
     * @param phone 登录标识（不按手机号格式拦截，去首尾空白后作为锁定计数的标识）
     * @param password 密码登录时必填
     * @param code 验证码登录时必填
     * @throws BizException 40001 缺少该方式的凭证；10011 模拟短信环境用验证码登录；10006 已锁定；10009 标识不是手机号或密码错误；
     *     10010 手机号未开通商家账号；10003 / 10004 验证码错误 / 过期
     */
    public MerchantLogin login(LoginMethod loginMethod, String phone, String password, String code) {
        requireCredential(loginMethod, password, code);
        if (loginMethod == LoginMethod.SMS && !isSmsLoginEnabled) {
            throw BizException.of(ErrorCode.ACCOUNT_SMS_LOGIN_UNSUPPORTED);
        }
        String loginKey = CodePoints.strip(phone);
        MerchantLogin login = loginGuardService.attempt(OperatorType.MERCHANT, loginKey, () -> {
            if (!PHONE.matcher(loginKey).matches()) {
                return new CredentialCheck.Failed<>(ErrorCode.ACCOUNT_CREDENTIALS_WRONG);
            }
            Merchant merchant =
                    merchantMapper.selectOne(new LambdaQueryWrapper<Merchant>().eq(Merchant::getPhone, loginKey));
            if (merchant == null) {
                return new CredentialCheck.Failed<>(ErrorCode.ACCOUNT_MERCHANT_NOT_OPENED);
            }
            Optional<ErrorCode> rejection = switch (loginMethod) {
                case PASSWORD ->
                    passwordHasher.matches(password, merchant.getPasswordHash())
                            ? Optional.empty()
                            : Optional.of(ErrorCode.ACCOUNT_CREDENTIALS_WRONG);
                case SMS -> smsCodeService.verifyAndUse(loginKey, SmsPurpose.MERCHANT_LOGIN, code);
            };
            if (rejection.isPresent()) {
                return new CredentialCheck.Failed<>(rejection.get());
            }
            OpenedSession session = sessionService.open(
                    OperatorType.MERCHANT,
                    merchant.getId(),
                    loginMethod,
                    false,
                    AdminSessions.VALIDITY,
                    AdminSessions.IDLE_TIMEOUT);
            return new CredentialCheck.Passed<>(new MerchantLogin(identityOf(merchant, session), session));
        });
        log.info(
                "merchant logged in: merchantId={}, loginMethod={}, role={}",
                login.identity().merchant().getId(),
                loginMethod,
                login.identity().role());
        return login;
    }

    /**
     * API-021 当前商家身份。
     *
     * @throws BizException 40101 会话对应的账号已不存在
     */
    public MerchantIdentity currentIdentity(CurrentUser user) {
        Merchant merchant = merchantMapper.selectById(user.accountId());
        if (merchant == null) {
            throw BizException.of(ErrorCode.UNAUTHENTICATED);
        }
        return new MerchantIdentity(
                merchant, merchantShopReader.findByMerchant(user).orElse(null));
    }

    private MerchantIdentity identityOf(Merchant merchant, OpenedSession session) {
        CurrentUser user =
                new CurrentUser(OperatorType.MERCHANT, merchant.getId(), SecureTokens.digest(session.token()));
        return new MerchantIdentity(
                merchant, merchantShopReader.findByMerchant(user).orElse(null));
    }

    private static void requireCredential(LoginMethod loginMethod, String password, String code) {
        if (loginMethod == LoginMethod.PASSWORD && password == null) {
            throw BizException.invalidField("password", FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
        if (loginMethod == LoginMethod.SMS && code == null) {
            throw BizException.invalidField("code", FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
    }
}
