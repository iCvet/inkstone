package com.inkstone.architecture.fixture.violation.trade.controller;

import com.inkstone.architecture.fixture.violation.cart.service.CartTarget;

/** 违规（入口层）：controller 调用其他模块（即使是下层模块的 service）。 */
public class ControllerCallingOtherModule {
    CartTarget cartTarget;
}
