package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** 商品状态（database.md 5.3 `prd_product.status`；买家端 LOCKED 显示「已被拍下」）。 */
public enum ProductStatus implements DictEnum {
    DRAFT("草稿"),
    ON_SALE("在售"),
    LOCKED("已锁定"),
    SOLD("已售出"),
    OFF_SHELF("已下架"),
    VIOLATION_OFF("违规下架"),
    DELETED("已删除");

    /**
     * 允许的转换（PRD 4.2.2 商品状态图，含买家、系统、支付通道、运营触发的转换）：其余一律不允许，{@code DELETED} 为终态。
     * 「已锁定 / 已售出」只用于孤品（{@code ck_prd_product_unique_status}），由调用方按商品类型保证。
     */
    private static final Map<ProductStatus, Set<ProductStatus>> TRANSITIONS = transitions();

    private final String label;

    ProductStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    /** 状态变更前调用（coding-standards 7.1「状态机」）：{@code from → to} 是否为 4.2.2 中的一条转换。 */
    public static boolean canTransit(ProductStatus from, ProductStatus to) {
        return TRANSITIONS.get(from).contains(to);
    }

    private static Map<ProductStatus, Set<ProductStatus>> transitions() {
        Map<ProductStatus, Set<ProductStatus>> map = new EnumMap<>(ProductStatus.class);
        // 商家：上架、删除
        map.put(DRAFT, EnumSet.of(ON_SALE, DELETED));
        // 商家下架；买家提交订单锁定；运营违规下架
        map.put(ON_SALE, EnumSet.of(OFF_SHELF, LOCKED, VIOLATION_OFF));
        // 订单取消释放；支付成功售出；运营违规下架（系统取消待支付订单）
        map.put(LOCKED, EnumSet.of(ON_SALE, SOLD, VIOLATION_OFF));
        // 发货前全额仅退款恢复在售；发货后退货退款 / 累计全额退款转下架；运营违规下架
        map.put(SOLD, EnumSet.of(ON_SALE, OFF_SHELF, VIOLATION_OFF));
        // 商家重新上架、删除（仅限从未产生过订单）；运营违规下架
        map.put(OFF_SHELF, EnumSet.of(ON_SALE, DELETED, VIOLATION_OFF));
        // 运营解除违规：按有无未全额退款的已支付订单回到已下架或已售出
        map.put(VIOLATION_OFF, EnumSet.of(OFF_SHELF, SOLD));
        map.put(DELETED, EnumSet.noneOf(ProductStatus.class));
        map.replaceAll((status, targets) -> Collections.unmodifiableSet(targets));
        return Collections.unmodifiableMap(map);
    }
}
