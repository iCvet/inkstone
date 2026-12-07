package com.inkstone.account.domain;

import com.inkstone.common.dict.DictEnum;

/** 验证码用途（database.md 5.1 `acc_sms_code.purpose`）。 */
public enum SmsPurpose implements DictEnum {
    BUYER_LOGIN("买家登录"),
    BUYER_PASSWORD("买家设置或重置密码"),
    MERCHANT_LOGIN("商家登录"),
    MERCHANT_REGISTER("商家申请账号注册"),
    MERCHANT_PASSWORD("商家重置密码");

    private final String label;

    SmsPurpose(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
