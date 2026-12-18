package com.inkstone.account.domain;

/** 商家后台的登录身份（API-021 {@code role}）：由是否已开通店铺区分，不落库。 */
public enum MerchantRole {
    /** 已开通店铺。 */
    MERCHANT,
    /** 入驻申请尚未通过（同一张 {@code acc_merchant}，REQ-039 规则 4）。 */
    APPLICANT
}
