package com.inkstone.fulfillment.dto;

import com.inkstone.fulfillment.domain.ExpressCompany;

/**
 * 快递公司与运单号（api/fulfillment.md 4.1 {@code modifications[].before / after}、4.3 {@code shipment_brief}）。
 *
 * @param expressCompanyName {@code OTHER} 时商家填写的名称，否则为 null
 */
public record ShipmentWaybill(ExpressCompany expressCompany, String expressCompanyName, String trackingNo) {}
