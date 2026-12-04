package com.inkstone.architecture.fixture.cart.service;

import com.inkstone.architecture.fixture.trade.mapper.FixtureOrderMapper;
import com.inkstone.architecture.fixture.trade.service.FixtureTradeService;

/** 违规：下层 cart 依赖上层 trade 的 service，并使用 trade 的 mapper。 */
public class FixtureCartService {
    FixtureTradeService tradeService;
    FixtureOrderMapper orderMapper;
}
