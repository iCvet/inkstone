package com.inkstone.architecture.fixture.violation.cart.service;

import com.inkstone.architecture.fixture.violation.trade.service.TradeTarget;

/** 违规（模块依赖方向）：下层 cart 依赖上层 trade。 */
public class ReverseDependencyService {
    TradeTarget tradeTarget;
}
