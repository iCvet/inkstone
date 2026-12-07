package com.inkstone.account.domain;

import com.inkstone.common.dict.DictEnum;

/** 登录方式（database.md 5.1 `acc_session.login_method`）。 */
public enum LoginMethod implements DictEnum {
    SMS("验证码登录"),
    PASSWORD("密码登录");

    private final String label;

    LoginMethod(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
