package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;
import java.util.Map;

/**
 * 订单取消原因（database.md 5.9 `trd_order.cancel_reason`；ux-spec 5.7.1 三端展示）。取消方由编码推出：前 3 个为买家取消，
 * 买家取消接口只接受这 3 个（REQ-029-AC6 / AC7）；后 3 个只由系统内部传入。
 */
public enum CancelReason implements DictEnum {
    BUYER_NOT_WANTED("不想买了", "买家取消 · 不想买了"),
    BUYER_WRONG_INFO("信息填错了", "买家取消 · 信息填错了"),
    BUYER_OTHER("其他", "买家取消 · 其他"),
    SYSTEM_PAY_TIMEOUT("超时未支付", "系统取消 · 超时未支付"),
    SYSTEM_PRODUCT_VIOLATION("商品已下架", "系统取消 · 商品违规下架"),
    SYSTEM_SHOP_FROZEN("商品已下架", "系统取消 · 店铺冻结");

    private final String buyerLabel;
    private final String merchantLabel;

    CancelReason(String buyerLabel, String merchantLabel) {
        this.buyerLabel = buyerLabel;
        this.merchantLabel = merchantLabel;
    }

    /** 中文名取商家端 / 运营端写法（能区分全部 6 项）。 */
    @Override
    public String label() {
        return merchantLabel;
    }

    /** 买家可选的取消原因（买家取消接口的服务端白名单）。 */
    public boolean isBuyerSelectable() {
        return name().startsWith("BUYER_");
    }

    /** 公共字典附加：买家端 PG-020 / PG-021 写法与商家端 / 运营端写法。 */
    @Override
    public Map<String, Object> extra() {
        return Map.of("buyer_label", buyerLabel, "merchant_label", merchantLabel);
    }
}
