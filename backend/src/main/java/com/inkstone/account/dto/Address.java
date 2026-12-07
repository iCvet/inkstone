package com.inkstone.account.dto;

import java.time.OffsetDateTime;

/**
 * 收货地址对象（api/account.md 4.1）：本人场景完整返回。订单地址快照字段名与之一致（去掉 {@code address_id}、{@code is_default}，
 * 见 trade.md 4.3 {@code ReceiverInfo}）。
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
        OffsetDateTime updatedAt) {}
