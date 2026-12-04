package com.inkstone.architecture.fixture.violation.trade.service;

import com.inkstone.architecture.fixture.violation.cart.mapper.CartItemMapper;

/** 违规（mapper 跨模块）：trade 使用 cart 的 mapper（方向合规，但应调用 cart 的 service）。 */
public class ServiceUsingForeignMapper {
    CartItemMapper cartItemMapper;
}
