package com.inkstone.account.controller;

import com.inkstone.account.domain.Session;
import com.inkstone.account.dto.buyer.BuyerProfile;
import com.inkstone.account.dto.buyer.CurrentBuyerResponse;
import com.inkstone.account.dto.buyer.CurrentBuyerResponse.SessionInfo;
import com.inkstone.account.dto.buyer.UpdateProfileRequest;
import com.inkstone.account.service.BuyerAccountService;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.GuestAllowed;
import com.inkstone.common.time.BeijingTime;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 买家本人账号：API-007 当前买家（含登录态）、API-008 修改昵称。 */
@RestController
@RequestMapping("/api/v1/buyer/account")
public class BuyerAccountController {

    private final BuyerAccountService buyerAccountService;
    private final SessionService sessionService;

    public BuyerAccountController(BuyerAccountService buyerAccountService, SessionService sessionService) {
        this.buyerAccountService = buyerAccountService;
        this.sessionService = sessionService;
    }

    /** API-007 当前买家：未登录或会话已过期时返回 {@code is_logged_in=false}，不报错。 */
    @GuestAllowed
    @GetMapping("/me")
    public CurrentBuyerResponse me(Optional<CurrentUser> user) {
        return user.flatMap(current -> sessionService
                        .find(current.tokenDigest())
                        .map(session -> new CurrentBuyerResponse(
                                true,
                                BuyerProfile.of(buyerAccountService.get(current.accountId())),
                                sessionInfo(session))))
                .orElseGet(CurrentBuyerResponse::guest);
    }

    /** API-008 修改昵称。 */
    @PatchMapping("/profile")
    public BuyerProfile updateProfile(CurrentUser user, @Valid @RequestBody UpdateProfileRequest request) {
        return BuyerProfile.of(buyerAccountService.updateNickname(user.accountId(), request.nickname()));
    }

    private static SessionInfo sessionInfo(Session session) {
        return new SessionInfo(
                session.getExpiresAt().atZone(BeijingTime.ZONE).toOffsetDateTime(),
                session.getIsRemember(),
                session.getIsDesktop());
    }
}
