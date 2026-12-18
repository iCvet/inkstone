package com.inkstone.account.controller;

import com.inkstone.account.dto.LogoutResponse;
import com.inkstone.account.dto.SendSmsCodeResponse;
import com.inkstone.account.dto.merchant.CurrentMerchantResponse;
import com.inkstone.account.dto.merchant.LoginOptionsResponse;
import com.inkstone.account.dto.merchant.MerchantLoginRequest;
import com.inkstone.account.dto.merchant.SendSmsCodeRequest;
import com.inkstone.account.service.MerchantAuthService;
import com.inkstone.account.service.MerchantIdentity;
import com.inkstone.account.service.MerchantLogin;
import com.inkstone.account.service.SentSmsCode;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.mask.Masks;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.GuestAllowed;
import com.inkstone.common.security.SecureCookie;
import com.inkstone.common.time.BeijingTime;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家 / 申请人登录与会话：API-017 可用登录方式、API-018 获取验证码、API-019 登录、API-020 退出、API-021 当前身份。会话 Cookie
 * {@code INK_M_SID}（{@code Path=/api/v1/merchant}，不带 {@code Max-Age}）。
 */
@RestController
@RequestMapping("/api/v1/merchant/auth")
public class MerchantAuthController {

    private final MerchantAuthService merchantAuthService;
    private final SessionService sessionService;

    public MerchantAuthController(MerchantAuthService merchantAuthService, SessionService sessionService) {
        this.merchantAuthService = merchantAuthService;
        this.sessionService = sessionService;
    }

    /** API-017 可用登录方式。 */
    @GuestAllowed
    @GetMapping("/login-options")
    public LoginOptionsResponse loginOptions() {
        return new LoginOptionsResponse(merchantAuthService.loginMethods(), merchantAuthService.isSmsLoginEnabled());
    }

    /** API-018 获取短信验证码。 */
    @GuestAllowed
    @PostMapping("/sms-codes")
    public SendSmsCodeResponse sendSmsCode(@Valid @RequestBody SendSmsCodeRequest request) {
        SentSmsCode sent = merchantAuthService.sendSmsCode(request.phone(), request.purpose());
        return new SendSmsCodeResponse(
                sent.resendInterval().toSeconds(),
                sent.expiresAt().atZone(BeijingTime.ZONE).toOffsetDateTime(),
                sent.demoCode(),
                Masks.phone(request.phone()));
    }

    /** API-019 登录：令牌只经 {@code Set-Cookie} 下发。 */
    @GuestAllowed
    @PostMapping("/login")
    public CurrentMerchantResponse login(
            @Valid @RequestBody MerchantLoginRequest request, HttpServletResponse response) {
        MerchantLogin login =
                merchantAuthService.login(request.loginMethod(), request.phone(), request.password(), request.code());
        SecureCookie.MERCHANT_SESSION.write(response, login.session().token());
        return toResponse(login.identity());
    }

    /** API-020 退出登录：未登录调用也返回成功。 */
    @GuestAllowed
    @PostMapping("/logout")
    public LogoutResponse logout(Optional<CurrentUser> user, HttpServletResponse response) {
        user.ifPresent(current -> sessionService.close(current.tokenDigest()));
        SecureCookie.MERCHANT_SESSION.clear(response);
        return new LogoutResponse(true);
    }

    /** API-021 当前商家身份（申请人可用）。 */
    @GetMapping("/me")
    public CurrentMerchantResponse me(CurrentUser user) {
        return toResponse(merchantAuthService.currentIdentity(user));
    }

    private static CurrentMerchantResponse toResponse(MerchantIdentity identity) {
        return CurrentMerchantResponse.of(identity.role(), identity.merchant(), identity.shop());
    }
}
