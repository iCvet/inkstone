package com.inkstone.architecture.fixture.trade.controller;

import com.inkstone.architecture.fixture.cart.service.FixtureCartService;
import com.inkstone.architecture.fixture.trade.mapper.FixtureOrderMapper;

/** 违规：controller 直接使用 mapper，并调用其他模块。 */
public class FixtureOrderController {
    FixtureOrderMapper orderMapper;
    FixtureCartService cartService;
}
