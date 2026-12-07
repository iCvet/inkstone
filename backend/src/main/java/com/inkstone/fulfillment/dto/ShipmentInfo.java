package com.inkstone.fulfillment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.fulfillment.domain.ExpressCompany;
import com.inkstone.trade.port.OrderView;
import com.inkstone.trade.port.OrderViewBlock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 发货信息（api/fulfillment.md 4.1，订单详情 {@code shipment}，不含轨迹）。
 *
 * @param trackingNo 运单号（当前最新）
 * @param updatedAt 最近修改物流时间
 * @param modifications 物流修改记录，时间倒序（商家、运营）；买家视图为 null，不输出
 */
@ViewShaped
public record ShipmentInfo(
        ExpressCompany expressCompany,
        String expressCompanyName,
        String trackingNo,
        OffsetDateTime shippedAt,
        OffsetDateTime updatedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Modification> modifications)
        implements OrderViewBlock.Shipment {

    /** 一次物流修改（REQ-031-AC4）。 */
    public record Modification(OffsetDateTime modifiedAt, ShipmentWaybill before, ShipmentWaybill after) {}

    /** 按视图取舍字段。 */
    public static ShipmentInfo of(
            OrderView view,
            ShipmentWaybill current,
            OffsetDateTime shippedAt,
            OffsetDateTime updatedAt,
            List<Modification> modifications) {
        return new ShipmentInfo(
                current.expressCompany(),
                current.expressCompanyName(),
                current.trackingNo(),
                shippedAt,
                updatedAt,
                view.isBackOffice() ? List.copyOf(modifications) : null);
    }
}
