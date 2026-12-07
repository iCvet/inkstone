package com.inkstone.trade.dto;

/** 商家、运营视图中的买家信息 {@code {nickname, phone_masked}}（api/trade.md 4.4、fulfillment.md 4.3）。 */
public record BuyerBrief(String nickname, String phoneMasked) {}
