package com.inkstone.architecture.fixture.scheduler;

import com.inkstone.architecture.fixture.trade.mapper.FixtureOrderMapper;

/** 违规：scheduler 直接使用 mapper。 */
public class FixtureJob {
    FixtureOrderMapper orderMapper;
}
