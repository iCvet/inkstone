package com.inkstone.common.audit;

import com.inkstone.common.dict.DictEnum;

/**
 * 操作日志动作（database.md 5.17 `sys_operation_log.action`）：按「对象_动作」命名，中文名为「含义」列（{@code action_label}）。
 * {@code SETTLEMENT_HOLD} 不写日志、编码保留不复用（TL-B16），因此不在本枚举。
 */
public enum OperationAction implements DictEnum {
    ORDER_CREATE(OperationTargetType.ORDER, "提交订单"),
    ORDER_PAY(OperationTargetType.ORDER, "支付成功"),
    ORDER_CANCEL(OperationTargetType.ORDER, "买家取消"),
    ORDER_TIMEOUT_CANCEL(OperationTargetType.ORDER, "超时未支付取消"),
    ORDER_SYSTEM_CANCEL(OperationTargetType.ORDER, "商品违规下架 / 店铺冻结连带取消"),
    ORDER_CONFIRM(OperationTargetType.ORDER, "确认收货"),
    SHIPMENT_CREATE(OperationTargetType.ORDER, "发货"),
    SHIPMENT_UPDATE(OperationTargetType.ORDER, "修改物流信息"),
    AFTERSALE_APPLY(OperationTargetType.AFTERSALE, "提交申请"),
    AFTERSALE_CANCEL(OperationTargetType.AFTERSALE, "买家撤销"),
    AFTERSALE_AGREE(OperationTargetType.AFTERSALE, "商家同意"),
    AFTERSALE_AUTO_AGREE(OperationTargetType.AFTERSALE, "P-04 到期自动同意"),
    AFTERSALE_REJECT(OperationTargetType.AFTERSALE, "拒绝申请"),
    AFTERSALE_RETURN_SHIP(OperationTargetType.AFTERSALE, "买家填写退货物流"),
    AFTERSALE_RECEIVE(OperationTargetType.AFTERSALE, "确认收到退货"),
    AFTERSALE_AUTO_RECEIVE(OperationTargetType.AFTERSALE, "P-06 到期自动确认收货"),
    AFTERSALE_INSPECTION_REJECT(OperationTargetType.AFTERSALE, "验货不通过"),
    AFTERSALE_CLOSE(OperationTargetType.AFTERSALE, "P-05 到期未寄回自动关闭"),
    AFTERSALE_DEADLINE_REMIND(OperationTargetType.AFTERSALE, "处理截止前 12 小时已提醒商家"),
    REFUND_SUCCEEDED(OperationTargetType.AFTERSALE, "退款成功"),
    REFUND_FAILED(OperationTargetType.AFTERSALE, "退款失败"),
    REFUND_RETRY(OperationTargetType.AFTERSALE, "运营重新发起退款"),
    RETURN_BACK_CREATE(OperationTargetType.RETURN_BACK, "生成异常款项退回单"),
    RETURN_BACK_SUCCEEDED(OperationTargetType.RETURN_BACK, "退回成功"),
    RETURN_BACK_FAILED(OperationTargetType.RETURN_BACK, "退回失败"),
    RETURN_BACK_RETRY(OperationTargetType.RETURN_BACK, "运营重新发起退回"),
    PRODUCT_VIOLATION_OFF(OperationTargetType.PRODUCT, "违规下架"),
    PRODUCT_VIOLATION_LIFT(OperationTargetType.PRODUCT, "解除违规"),
    PRODUCT_CREATE(OperationTargetType.PRODUCT, "新建商品"),
    PRODUCT_LIST(OperationTargetType.PRODUCT, "上架"),
    PRODUCT_DELIST(OperationTargetType.PRODUCT, "下架"),
    PRODUCT_DELETE(OperationTargetType.PRODUCT, "删除"),
    PRODUCT_PRICE_UPDATE(OperationTargetType.PRODUCT, "非草稿商品改价"),
    SHOP_FREEZE(OperationTargetType.SHOP, "冻结"),
    SHOP_UNFREEZE(OperationTargetType.SHOP, "解除冻结"),
    SHOP_PROFILE_UPDATE(OperationTargetType.SHOP, "修改店铺信息"),
    RETURN_ADDRESS_CREATE(OperationTargetType.SHOP, "退货地址新增"),
    RETURN_ADDRESS_UPDATE(OperationTargetType.SHOP, "退货地址修改"),
    RETURN_ADDRESS_DELETE(OperationTargetType.SHOP, "退货地址删除"),
    RETURN_ADDRESS_SET_DEFAULT(OperationTargetType.SHOP, "退货地址设为默认"),
    ARCHIVE_CREATE(OperationTargetType.ARCHIVE, "新建档案 / 基于生效版本发起修改"),
    ARCHIVE_SAVE(OperationTargetType.ARCHIVE, "保存草稿"),
    ARCHIVE_SUBMIT(OperationTargetType.ARCHIVE, "提交审核"),
    ARCHIVE_WITHDRAW(OperationTargetType.ARCHIVE, "撤回"),
    ARCHIVE_ABANDON(OperationTargetType.ARCHIVE, "放弃版本"),
    ARCHIVE_APPROVE(OperationTargetType.ARCHIVE, "审核通过"),
    ARCHIVE_REJECT(OperationTargetType.ARCHIVE, "驳回"),
    ARCHIVE_OFFLINE(OperationTargetType.ARCHIVE, "下线"),
    ARCHIVE_EXPIRE(OperationTargetType.ARCHIVE, "新版本通过或商品删除 → 已失效"),
    ARCHIVE_VOID(OperationTargetType.ARCHIVE, "商品删除 → 已作废"),
    ENTRY_CREATE(OperationTargetType.KNOWLEDGE_ENTRY, "新建"),
    ENTRY_SAVE(OperationTargetType.KNOWLEDGE_ENTRY, "保存草稿 / 修订稿"),
    ENTRY_PUBLISH(OperationTargetType.KNOWLEDGE_ENTRY, "首次发布"),
    ENTRY_REVISION_PUBLISH(OperationTargetType.KNOWLEDGE_ENTRY, "修订稿发布"),
    ENTRY_OFFLINE(OperationTargetType.KNOWLEDGE_ENTRY, "下线"),
    ENTRY_REPUBLISH(OperationTargetType.KNOWLEDGE_ENTRY, "重新发布"),
    ENTRY_DELETE(OperationTargetType.KNOWLEDGE_ENTRY, "删除草稿"),
    APPLICATION_SUBMIT(OperationTargetType.APPLICATION, "提交"),
    APPLICATION_WITHDRAW(OperationTargetType.APPLICATION, "撤回"),
    APPLICATION_APPROVE(OperationTargetType.APPLICATION, "审核通过"),
    APPLICATION_REJECT(OperationTargetType.APPLICATION, "驳回"),
    SETTLEMENT_CREATE(OperationTargetType.SETTLEMENT, "订单完成生成记录"),
    SETTLEMENT_ADJUST(OperationTargetType.SETTLEMENT, "退款冲减"),
    SETTLEMENT_SETTLEABLE(OperationTargetType.SETTLEMENT, "转为可结算"),
    SETTLEMENT_CANCEL(OperationTargetType.SETTLEMENT, "冲减为 0 转已取消"),
    SETTLEMENT_EXECUTE(OperationTargetType.SETTLEMENT, "执行结算"),
    PARAM_UPDATE(OperationTargetType.PARAM, "修改参数"),
    GUIDE_FEEDBACK_AUDIT(OperationTargetType.GUIDE_FEEDBACK, "抽检标记处理结果");

    private final OperationTargetType targetType;
    private final String label;

    OperationAction(OperationTargetType targetType, String label) {
        this.targetType = targetType;
        this.label = label;
    }

    /** 动作所属的对象类型（database.md 5.17「对象」列）：写日志时 {@code target_type} 必须与之一致。 */
    public OperationTargetType targetType() {
        return targetType;
    }

    @Override
    public String label() {
        return label;
    }
}
