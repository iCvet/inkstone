package com.inkstone.trade.dto;

import com.inkstone.trade.domain.ConfirmReceiptDisabledReason;

/**
 * 买家订单操作（api/trade.md 4.5）：按钮可用性由服务端计算，前端不推算规则。
 *
 * @param isPayConfirming 待支付且已到支付截止：「支付时间已到，正在确认支付结果…」
 * @param canMergePay 可参与合并支付勾选
 */
public record BuyerOrderActions(
        Boolean canPay,
        Boolean canCancel,
        Boolean isPayConfirming,
        Boolean canConfirmReceipt,
        ConfirmReceiptDisabledReason confirmReceiptDisabledReason,
        Boolean canMergePay) {}
