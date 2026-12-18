package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.MerchantRole;
import com.inkstone.account.domain.SmsPurpose;
import com.inkstone.account.mapper.MerchantMapper;
import com.inkstone.account.port.MerchantShopReader;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 登录方式随短信适配器切换（REQ-002 规则 1）：真实短信环境的分支只能在单元测试中覆盖，模拟短信环境由 {@code MerchantAuthIT} 覆盖。 */
class MerchantAuthServiceTest {

    private static final String PHONE = "13800000101";

    private final SmsCodeService smsCodeService = mock(SmsCodeService.class);
    private final LoginGuardService loginGuardService = mock(LoginGuardService.class);
    private final SessionService sessionService = mock(SessionService.class);
    private final MerchantMapper merchantMapper = mock(MerchantMapper.class);
    private final MerchantShopReader shopReader = mock(MerchantShopReader.class);

    @Test
    @DisplayName("REQ-002 规则 1 真实短信环境：可用密码与验证码两种方式，可获取商家登录验证码")
    void realSmsEnablesSmsLogin() {
        MerchantAuthService service = service("aliyun");
        assertThat(service.isSmsLoginEnabled()).isTrue();
        assertThat(service.loginMethods()).containsExactly(LoginMethod.PASSWORD, LoginMethod.SMS);

        SentSmsCode sent = new SentSmsCode(LocalDateTime.of(2026, 12, 18, 10, 5), Duration.ofSeconds(60), null);
        when(smsCodeService.send(PHONE, SmsPurpose.MERCHANT_LOGIN)).thenReturn(sent);
        assertThat(service.sendSmsCode(PHONE, SmsPurpose.MERCHANT_LOGIN)).isSameAs(sent);
    }

    @Test
    @DisplayName("REQ-002-AC5 模拟短信环境：只有密码；商家登录验证码 10011 且不发送，申请注册验证码照常发送")
    void mockSmsDisablesSmsLogin() {
        MerchantAuthService service = service(MerchantAuthService.MOCK_SMS_PROVIDER);
        assertThat(service.isSmsLoginEnabled()).isFalse();
        assertThat(service.loginMethods()).containsExactly(LoginMethod.PASSWORD);

        assertCode(
                () -> service.sendSmsCode(PHONE, SmsPurpose.MERCHANT_LOGIN), ErrorCode.ACCOUNT_SMS_LOGIN_UNSUPPORTED);
        verifyNoInteractions(smsCodeService);
        service.sendSmsCode(PHONE, SmsPurpose.MERCHANT_REGISTER);
        verify(smsCodeService).send(PHONE, SmsPurpose.MERCHANT_REGISTER);
    }

    @Test
    @DisplayName("REQ-002-AC5 模拟短信环境用验证码登录 → 10011，不进入失败计数")
    void mockSmsRejectsSmsLoginBeforeGuard() {
        assertCode(
                () -> service(MerchantAuthService.MOCK_SMS_PROVIDER).login(LoginMethod.SMS, PHONE, null, "123456"),
                ErrorCode.ACCOUNT_SMS_LOGIN_UNSUPPORTED);
        verifyNoInteractions(loginGuardService, smsCodeService);
    }

    @Test
    @DisplayName("缺少所选方式的凭证 → 40001 REQUIRED（参数校验先于 10011 与失败计数）")
    void requiresCredentialOfMethod() {
        MerchantAuthService service = service(MerchantAuthService.MOCK_SMS_PROVIDER);
        assertField(() -> service.login(LoginMethod.PASSWORD, PHONE, null, "123456"), "password");
        assertField(() -> service.login(LoginMethod.SMS, PHONE, "secret", null), "code");
        verifyNoInteractions(loginGuardService);
    }

    @Test
    @DisplayName("真实短信环境验证码登录：校验并使用 MERCHANT_LOGIN 验证码，通过后建立空闲 2 小时、绝对 24 小时的会话")
    void smsLoginInRealSmsEnvironment() {
        passThroughGuard();
        Merchant merchant = merchant();
        when(merchantMapper.selectOne(any())).thenReturn(merchant);
        when(smsCodeService.verifyAndUse(PHONE, SmsPurpose.MERCHANT_LOGIN, "123456"))
                .thenReturn(Optional.empty());
        OpenedSession opened =
                new OpenedSession("token", LocalDateTime.of(2026, 12, 19, 10, 0), Duration.ofHours(24), false);
        when(sessionService.open(
                        OperatorType.MERCHANT, 101L, LoginMethod.SMS, false, Duration.ofHours(24), Duration.ofHours(2)))
                .thenReturn(opened);
        when(shopReader.findByMerchant(any())).thenReturn(Optional.empty());

        MerchantLogin login = service("aliyun").login(LoginMethod.SMS, " " + PHONE + " ", null, "123456");

        assertThat(login.session()).isSameAs(opened);
        assertThat(login.identity().role()).isEqualTo(MerchantRole.APPLICANT);
        verify(loginGuardService).attempt(eq(OperatorType.MERCHANT), eq(PHONE), any());
    }

    @Test
    @DisplayName("真实短信环境验证码错误 → 10003（计失败），不建会话")
    void wrongSmsCode() {
        passThroughGuard();
        when(merchantMapper.selectOne(any())).thenReturn(merchant());
        when(smsCodeService.verifyAndUse(PHONE, SmsPurpose.MERCHANT_LOGIN, "654321"))
                .thenReturn(Optional.of(ErrorCode.ACCOUNT_SMS_CODE_WRONG));
        assertCode(
                () -> service("aliyun").login(LoginMethod.SMS, PHONE, null, "654321"),
                ErrorCode.ACCOUNT_SMS_CODE_WRONG);
        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("API-019 校验顺序：标识不是手机号 → 10009（不查账号）；手机号未开通 → 10010")
    void identifierChecks() {
        passThroughGuard();
        MerchantAuthService service = service("aliyun");
        assertCode(() -> service.login(LoginMethod.SMS, "admin", null, "123456"), ErrorCode.ACCOUNT_CREDENTIALS_WRONG);
        verifyNoInteractions(merchantMapper);
        assertCode(() -> service.login(LoginMethod.SMS, PHONE, null, "123456"), ErrorCode.ACCOUNT_MERCHANT_NOT_OPENED);
        verifyNoInteractions(smsCodeService, sessionService);
    }

    private MerchantAuthService service(String smsProvider) {
        return new MerchantAuthService(
                smsCodeService,
                loginGuardService,
                sessionService,
                merchantMapper,
                new PasswordHasher(),
                shopReader,
                smsProvider);
    }

    /** 锁定计数的替身：直接执行凭证校验，失败时按其错误码抛出。 */
    @SuppressWarnings("unchecked")
    private void passThroughGuard() {
        when(loginGuardService.attempt(any(), any(), any())).thenAnswer(invocation -> {
            CredentialCheck<Object> check = ((Supplier<CredentialCheck<Object>>) invocation.getArgument(2)).get();
            return switch (check) {
                case CredentialCheck.Passed<Object>(Object value) -> value;
                case CredentialCheck.Failed<Object>(ErrorCode errorCode) -> throw BizException.of(errorCode);
            };
        });
    }

    private static Merchant merchant() {
        Merchant merchant = new Merchant();
        merchant.setId(101L);
        merchant.setPhone(PHONE);
        return merchant;
    }

    private static void assertCode(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(
                        BizException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private static void assertField(Runnable call, String field) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
            assertThat(e.getFieldErrors()).singleElement().satisfies(item -> {
                assertThat(item.field()).isEqualTo(field);
                assertThat(item.code()).isEqualTo(FieldErrorItem.REQUIRED);
            });
        });
    }
}
