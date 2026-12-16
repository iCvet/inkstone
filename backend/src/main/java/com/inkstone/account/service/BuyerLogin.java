package com.inkstone.account.service;

import com.inkstone.account.domain.Buyer;

/**
 * 买家登录成功。
 *
 * @param isNewBuyer 本次是否自动注册
 */
public record BuyerLogin(Buyer buyer, boolean isNewBuyer, OpenedSession session) {}
