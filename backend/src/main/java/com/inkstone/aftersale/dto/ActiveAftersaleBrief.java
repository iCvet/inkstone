package com.inkstone.aftersale.dto;

import com.inkstone.aftersale.domain.AftersaleStatus;
import com.inkstone.aftersale.domain.AftersaleType;
import com.inkstone.trade.port.OrderViewBlock;

/** 进行中售后摘要（api/fulfillment.md 4.3 {@code active_aftersale}）：「售后：待商家处理（仅退款）」。 */
public record ActiveAftersaleBrief(String aftersaleNo, AftersaleType aftersaleType, AftersaleStatus status)
        implements OrderViewBlock.ActiveAftersale {}
