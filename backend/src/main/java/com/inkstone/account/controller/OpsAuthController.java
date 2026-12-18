package com.inkstone.account.controller;

import com.inkstone.account.dto.LogoutResponse;
import com.inkstone.account.dto.ops.CurrentOpsResponse;
import com.inkstone.account.dto.ops.OpsLoginRequest;
import com.inkstone.account.service.OpsAuthService;
import com.inkstone.account.service.OpsLogin;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.GuestAllowed;
import com.inkstone.common.security.SecureCookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运营登录与会话：API-022 登录、API-023 退出、API-024 当前身份。会话 Cookie {@code INK_O_SID}（{@code Path=/api/v1/ops}，不带
 * {@code Max-Age}）。
 */
@RestController
@RequestMapping("/api/v1/ops/auth")
public class OpsAuthController {

    private final OpsAuthService opsAuthService;
    private final SessionService sessionService;

    public OpsAuthController(OpsAuthService opsAuthService, SessionService sessionService) {
        this.opsAuthService = opsAuthService;
        this.sessionService = sessionService;
    }

    /** API-022 登录：令牌只经 {@code Set-Cookie} 下发。 */
    @GuestAllowed
    @PostMapping("/login")
    public CurrentOpsResponse login(@Valid @RequestBody OpsLoginRequest request, HttpServletResponse response) {
        OpsLogin login = opsAuthService.login(request.username(), request.password());
        SecureCookie.OPS_SESSION.write(response, login.session().token());
        return CurrentOpsResponse.of(login.ops());
    }

    /** API-023 退出登录：未登录调用也返回成功。 */
    @GuestAllowed
    @PostMapping("/logout")
    public LogoutResponse logout(Optional<CurrentUser> user, HttpServletResponse response) {
        user.ifPresent(current -> sessionService.close(current.tokenDigest()));
        SecureCookie.OPS_SESSION.clear(response);
        return new LogoutResponse(true);
    }

    /** API-024 当前运营身份。 */
    @GetMapping("/me")
    public CurrentOpsResponse me(CurrentUser user) {
        return CurrentOpsResponse.of(opsAuthService.currentOps(user));
    }
}
