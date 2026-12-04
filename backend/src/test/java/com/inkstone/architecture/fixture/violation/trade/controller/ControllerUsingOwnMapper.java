package com.inkstone.architecture.fixture.violation.trade.controller;

import com.inkstone.architecture.fixture.violation.trade.mapper.TradeOrderMapper;

/** 违规（入口层）：controller 直接使用本模块 mapper。 */
public class ControllerUsingOwnMapper {
    TradeOrderMapper orderMapper;
}
