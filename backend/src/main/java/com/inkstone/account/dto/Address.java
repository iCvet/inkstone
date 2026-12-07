package com.inkstone.account.dto;

import java.time.OffsetDateTime;

/**
 * 收货地址对象（api/account.md 4.1）：本人场景完整返回。订单地址快照字段名与之一致（去掉 {@code address_id}、{@code is_default}，
 * 见 trade.md 4.3 {@code ReceiverInfo}）。
 *
 * <p>{@link #toString()} 只输出地址 ID、脱敏手机号与省市区（coding-standards 4.2），防止整体打印进日志。
 */
public record Address(
        Long addressId,
        String receiverName,
        String receiverPhone,
        String provinceCode,
        String provinceName,
        String cityCode,
        String cityName,
        String districtCode,
        String districtName,
        String detail,
        Boolean isDefault,
        OffsetDateTime updatedAt) {

    private static final int PHONE_LENGTH = 11;

    /** 只含地址 ID、脱敏手机号（前 3 + **** + 后 4）与省市区；不含收货人、完整手机号与详细地址（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "Address[addressId=" + addressId + ", receiverPhoneMasked=" + maskPhone(receiverPhone) + ", region="
                + provinceName + cityName + districtName + "]";
    }

    /** 仅供 toString：非 11 位号码整体隐去，避免泄露（通用脱敏工具归 T-006 common/mask）。 */
    private static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        return phone.length() == PHONE_LENGTH ? phone.substring(0, 3) + "****" + phone.substring(7) : "****";
    }
}
