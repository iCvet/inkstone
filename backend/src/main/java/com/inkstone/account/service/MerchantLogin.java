package com.inkstone.account.service;

/** 商家 / 申请人登录成功。 */
public record MerchantLogin(MerchantIdentity identity, OpenedSession session) {}
