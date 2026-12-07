package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 售后单状态（database.md 5.12 `as_aftersale.status`）。进行中售后集合用于：禁止发货（仅退款时）、暂停自动确认、阻止转可结算、
 * 同一订单商品同一时刻最多 1 个。
 */
public enum AftersaleStatus implements DictEnum {
    PENDING_MERCHANT("待商家处理", true),
    PENDING_RETURN("待买家退货", true),
    PENDING_RECEIPT("待商家收货", true),
    REFUNDING("退款中", true),
    REFUND_FAILED("退款异常", true),
    REFUNDED("已退款", false),
    CANCELLED("已撤销", false),
    CLOSED("已关闭", false),
    REJECTED("已拒绝", false);

    /** 进行中售后集合。 */
    public static final Set<AftersaleStatus> ACTIVE;

    static {
        EnumSet<AftersaleStatus> active = EnumSet.noneOf(AftersaleStatus.class);
        for (AftersaleStatus status : values()) {
            if (status.active) {
                active.add(status);
            }
        }
        ACTIVE = Collections.unmodifiableSet(active);
    }

    private final String label;
    private final boolean active;

    AftersaleStatus(String label, boolean active) {
        this.label = label;
        this.active = active;
    }

    @Override
    public String label() {
        return label;
    }

    /** 是否为进行中售后；其余为终态。 */
    public boolean isActive() {
        return active;
    }
}
