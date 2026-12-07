package com.inkstone.trade.dto;

/**
 * 收货信息（api/trade.md 4.3）：订单地址快照，字段名与 account {@code Address} 一致。
 *
 * <p>{@link #toString()} 只输出脱敏手机号与省市区（coding-standards 4.2），防止整体打印进日志。
 *
 * @param receiverPhone 完整手机号；脱敏视图为 null
 * @param receiverPhoneMasked 脱敏手机号（所有视图都返回）
 * @param detail 详细地址；脱敏视图为 null
 * @param isMasked 本次返回是否为脱敏形态
 */
public record ReceiverInfo(
        String receiverName,
        String receiverPhone,
        String receiverPhoneMasked,
        String provinceName,
        String cityName,
        String districtName,
        String detail,
        Boolean isMasked) {

    /** 完整形态（买家本人、商家待发货 / 已发货详情）。 */
    public static ReceiverInfo full(
            String receiverName,
            String receiverPhone,
            String receiverPhoneMasked,
            String provinceName,
            String cityName,
            String districtName,
            String detail) {
        return new ReceiverInfo(
                receiverName, receiverPhone, receiverPhoneMasked, provinceName, cityName, districtName, detail, false);
    }

    /** 脱敏形态：不返回完整手机号与详细地址（api.md 1.13）。 */
    public ReceiverInfo masked() {
        return new ReceiverInfo(
                receiverName, null, receiverPhoneMasked, provinceName, cityName, districtName, null, true);
    }

    /** 只含脱敏手机号与省市区；不含收货人、完整手机号与详细地址（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "ReceiverInfo[receiverPhoneMasked=" + receiverPhoneMasked + ", region=" + provinceName + cityName
                + districtName + ", isMasked=" + isMasked + "]";
    }
}
