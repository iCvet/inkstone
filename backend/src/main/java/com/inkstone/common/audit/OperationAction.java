package com.inkstone.common.audit;

import com.inkstone.common.dict.DictEnum;

/**
 * 操作日志动作（database.md 5.17 `sys_operation_log.action`）：按「对象_动作」命名，中文名为「含义」列（{@code action_label}）。
 * {@code SETTLEMENT_HOLD} 不写日志、编码保留不复用（TL-B16），因此不在本枚举。
 */
public enum OperationAction implements DictEnum {
    ORDER_CREATE("提交订单"),
    ORDER_PAY("支付成功"),
    ORDER_CANCEL("买家取消"),
    ORDER_TIMEOUT_CANCEL("超时未支付取消"),
    ORDER_SYSTEM_CANCEL("商品违规下架 / 店铺冻结连带取消"),
    ORDER_CONFIRM("确认收货"),
    SHIPMENT_CREATE("发货"),
    SHIPMENT_UPDATE("修改物流信息"),
    AFTERSALE_APPLY("提交申请"),
    AFTERSALE_CANCEL("买家撤销"),
    AFTERSALE_AGREE("商家同意"),
    AFTERSALE_AUTO_AGREE("P-04 到期自动同意"),
    AFTERSALE_REJECT("拒绝申请"),
    AFTERSALE_RETURN_SHIP("买家填写退货物流"),
    AFTERSALE_RECEIVE("确认收到退货"),
    AFTERSALE_AUTO_RECEIVE("P-06 到期自动确认收货"),
    AFTERSALE_INSPECTION_REJECT("验货不通过"),
    AFTERSALE_CLOSE("P-05 到期未寄回自动关闭"),
    AFTERSALE_DEADLINE_REMIND("处理截止前 12 小时已提醒商家"),
    REFUND_SUCCEEDED("退款成功"),
    REFUND_FAILED("退款失败"),
    REFUND_RETRY("运营重新发起退款"),
    RETURN_BACK_CREATE("生成异常款项退回单"),
    RETURN_BACK_SUCCEEDED("退回成功"),
    RETURN_BACK_FAILED("退回失败"),
    RETURN_BACK_RETRY("运营重新发起退回"),
    PRODUCT_VIOLATION_OFF("违规下架"),
    PRODUCT_VIOLATION_LIFT("解除违规"),
    SHOP_FREEZE("冻结"),
    SHOP_UNFREEZE("解除冻结"),
    SHOP_PROFILE_UPDATE("修改店铺信息"),
    RETURN_ADDRESS_CREATE("退货地址新增"),
    RETURN_ADDRESS_UPDATE("退货地址修改"),
    RETURN_ADDRESS_DELETE("退货地址删除"),
    RETURN_ADDRESS_SET_DEFAULT("退货地址设为默认"),
    ARCHIVE_CREATE("新建档案 / 基于生效版本发起修改"),
    ARCHIVE_SAVE("保存草稿"),
    ARCHIVE_SUBMIT("提交审核"),
    ARCHIVE_WITHDRAW("撤回"),
    ARCHIVE_ABANDON("放弃版本"),
    ARCHIVE_APPROVE("审核通过"),
    ARCHIVE_REJECT("驳回"),
    ARCHIVE_OFFLINE("下线"),
    ARCHIVE_EXPIRE("新版本通过或商品删除 → 已失效"),
    ARCHIVE_VOID("商品删除 → 已作废"),
    ENTRY_CREATE("新建"),
    ENTRY_SAVE("保存草稿 / 修订稿"),
    ENTRY_PUBLISH("首次发布"),
    ENTRY_REVISION_PUBLISH("修订稿发布"),
    ENTRY_OFFLINE("下线"),
    ENTRY_REPUBLISH("重新发布"),
    ENTRY_DELETE("删除草稿"),
    APPLICATION_SUBMIT("提交"),
    APPLICATION_WITHDRAW("撤回"),
    APPLICATION_APPROVE("审核通过"),
    APPLICATION_REJECT("驳回"),
    SETTLEMENT_CREATE("订单完成生成记录"),
    SETTLEMENT_ADJUST("退款冲减"),
    SETTLEMENT_SETTLEABLE("转为可结算"),
    SETTLEMENT_CANCEL("冲减为 0 转已取消"),
    SETTLEMENT_EXECUTE("执行结算"),
    PARAM_UPDATE("修改参数"),
    GUIDE_FEEDBACK_AUDIT("抽检标记处理结果");

    private final String label;

    OperationAction(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
