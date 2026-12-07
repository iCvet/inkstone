package com.inkstone.message.domain;

import com.inkstone.common.dict.DictEnum;

/** 站内消息接收方（database.md 5.14 `msg_notice.receiver_type`；运营后台没有站内消息）。 */
public enum NoticeReceiverType implements DictEnum {
    BUYER("买家"),
    MERCHANT("商家");

    private final String label;

    NoticeReceiverType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
