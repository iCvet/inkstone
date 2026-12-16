package com.inkstone.account.controller;

import com.inkstone.account.dto.buyer.BuyerProfile;
import com.inkstone.account.dto.buyer.LogoutResponse;
import com.inkstone.account.dto.buyer.SendSmsCodeRequest;
import com.inkstone.account.dto.buyer.SendSmsCodeResponse;
import com.inkstone.account.dto.buyer.SmsLoginRequest;
import com.inkstone.account.dto.buyer.SmsLoginResponse;
import com.inkstone.account.service.BuyerAuthService;
import com.inkstone.account.service.BuyerLogin;
import com.inkstone.account.service.OpenedSession;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 买家登录与退出：API-001 获取验证码、API-002 验证码登录、API-006 退出。 */
@RestController
@RequestMapping("/api/v1/buyer/auth")
public class BuyerAuthController {

    private final BuyerAuthService buyerAuthService;
    private final SessionService sessionService;

    public BuyerAuthController(BuyerAuthService buyerAuthService, SessionService sessionService) {
        this.buyerAuthService = buyerAuthService;
        this.sessionService = sessionService;
    }

    /** API-001 获取短信验证码。 */
    @GuestAllowed
    @PostMapping("/sms-codes")
    public SendSmsCodeResponse sendSmsCode(@Valid @RequestBody SendSmsCodeRequest request) {
        SentSmsCode sent = buyerAuthService.sendSmsCode(request.phone(), request.purpose());
        return new SendSmsCodeResponse(
                sent.resendInterval().toSeconds(),
                sent.expiresAt().atZone(BeijingTime.ZONE).toOffsetDateTime(),
                sent.demoCode(),
                Masks.phone(request.phone()));
    }

    /** API-002 验证码登录（未注册自动注册）：令牌只经 {@code Set-Cookie} 下发。 */
    @GuestAllowed
    @PostMapping("/sms-login")
    public SmsLoginResponse smsLogin(@Valid @RequestBody SmsLoginRequest request, HttpServletResponse response) {
        BuyerLogin login = buyerAuthService.loginBySms(
                request.phone(), request.code(), request.agreeTerms(), request.isRemember());
        OpenedSession session = login.session();
        if (session.isRemember()) {
            SecureCookie.BUYER_SESSION.write(response, session.token(), session.validity());
        } else {
            SecureCookie.BUYER_SESSION.write(response, session.token());
        }
        return new SmsLoginResponse(
                BuyerProfile.of(login.buyer()),
                login.isNewBuyer(),
                session.expiresAt().atZone(BeijingTime.ZONE).toOffsetDateTime());
    }

    /** API-006 退出登录：未登录调用也返回成功；会话 Cookie 与游客键一并清除。 */
    @GuestAllowed
    @PostMapping("/logout")
    public LogoutResponse logout(Optional<CurrentUser> user, HttpServletResponse response) {
        user.ifPresent(current -> sessionService.close(current.tokenDigest()));
        SecureCookie.BUYER_SESSION.clear(response);
        SecureCookie.GUEST_KEY.clear(response);
        return new LogoutResponse(true);
    }
}
