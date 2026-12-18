package com.inkstone.account.dto.merchant;

import com.inkstone.account.domain.LoginMethod;
import java.util.List;

/**
 * API-017 响应。
 *
 * @param methods 可用的登录方式：模拟短信环境只有 {@code PASSWORD}
 * @param isSmsLoginEnabled 是否允许验证码登录（页面据此显示验证码页签）
 */
public record LoginOptionsResponse(List<LoginMethod> methods, boolean isSmsLoginEnabled) {}
