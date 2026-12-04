package com.inkstone.architecture.fixture.compliant.message.realtime;

import com.inkstone.architecture.fixture.compliant.message.service.PushService;

/** 合规：realtime 入口只调本模块 service。 */
public class PushWebSocketHandler {
    PushService pushService;
}
