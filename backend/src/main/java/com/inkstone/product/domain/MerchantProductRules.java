package com.inkstone.product.domain;

import com.inkstone.common.error.ErrorCode;
import java.util.Optional;

/**
 * 商家写操作的状态规则（api/product.md 1 节状态表，REQ-008 规则 4）：同一个纯函数既用于写接口的状态判定，也用于列表 / 详情返回的
 * {@code actions}（coding-standards 6-3「页面与服务端同一份规则」）。表中「—」（该状态没有此动作）为 12409。
 */
public final class MerchantProductRules {

    /** 已锁定时「下架」的禁用原因：按 REQ-008-AC3 与 PG-110 的提示文字，不用 12003 的文案。 */
    static final String LOCKED_DELIST_REASON = "商品已被拍下，无法修改";

    private MerchantProductRules() {}

    /**
     * 该状态下不能执行此操作时的错误码；可以执行时为空。
     *
     * @param everOrdered 是否产生过订单（{@code is_ever_ordered}），只影响「已下架」的删除
     */
    public static Optional<ErrorCode> denial(ProductStatus status, boolean everOrdered, MerchantProductAction action) {
        if (status == ProductStatus.DELETED) {
            return Optional.of(ErrorCode.PRODUCT_NOT_FOUND);
        }
        ErrorCode code = switch (action) {
            case EDIT ->
                switch (status) {
                    case LOCKED -> ErrorCode.PRODUCT_LOCKED_NOT_EDITABLE;
                    case SOLD -> ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY;
                    default -> null;
                };
            case EDIT_DESCRIPTION -> null;
            case LIST ->
                switch (status) {
                    case DRAFT, OFF_SHELF -> null;
                    case SOLD -> ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY;
                    case VIOLATION_OFF -> ErrorCode.PRODUCT_VIOLATION_NOT_LISTABLE;
                    default -> ErrorCode.PRODUCT_STATUS_CHANGED;
                };
            case DELIST ->
                switch (status) {
                    case ON_SALE -> null;
                    case LOCKED -> ErrorCode.PRODUCT_LOCKED_NOT_DELISTABLE;
                    case SOLD -> ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY;
                    default -> ErrorCode.PRODUCT_STATUS_CHANGED;
                };
            case DELETE ->
                switch (status) {
                    case DRAFT -> null;
                    case OFF_SHELF -> everOrdered ? ErrorCode.PRODUCT_ORDERED_NOT_DELETABLE : null;
                    case ON_SALE -> ErrorCode.PRODUCT_ON_SALE_NOT_DELETABLE;
                    case LOCKED -> ErrorCode.PRODUCT_LOCKED_NOT_EDITABLE;
                    case SOLD -> ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY;
                    default -> ErrorCode.PRODUCT_VIOLATION_NOT_DELETABLE;
                };
        };
        return Optional.ofNullable(code);
    }

    /**
     * 页面上「不可用」的原因（4.2 {@code actions.disabled_reasons}）：只有业务规则禁止的操作有原因；该状态下本就没有的操作（12409）
     * 不显示按钮，没有原因，返回空。
     */
    public static Optional<String> disabledReason(
            ProductStatus status, boolean everOrdered, MerchantProductAction action) {
        return denial(status, everOrdered, action)
                .filter(code -> code != ErrorCode.PRODUCT_STATUS_CHANGED && code != ErrorCode.PRODUCT_NOT_FOUND)
                .map(code -> code == ErrorCode.PRODUCT_LOCKED_NOT_DELISTABLE
                        ? LOCKED_DELIST_REASON
                        : code.getMessageTemplate());
    }

    /**
     * 该状态下是否存在此操作（状态表中不是「—」）：可以执行，或被业务规则禁止（有禁用原因）。页面按「按钮可见 = 可用或有原因」显示，
     * 店铺冻结时也只为存在的操作给原因（api/product.md 4.2）。
     */
    public static boolean exists(ProductStatus status, boolean everOrdered, MerchantProductAction action) {
        return denial(status, everOrdered, action)
                .filter(code -> code == ErrorCode.PRODUCT_STATUS_CHANGED || code == ErrorCode.PRODUCT_NOT_FOUND)
                .isEmpty();
    }

    /** 已锁定、已售出只能改描述（{@code editable_scope = DESCRIPTION_ONLY}）。 */
    public static boolean isDescriptionOnly(ProductStatus status) {
        return status == ProductStatus.LOCKED || status == ProductStatus.SOLD;
    }
}
