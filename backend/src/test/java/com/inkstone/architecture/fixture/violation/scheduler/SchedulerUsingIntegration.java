package com.inkstone.architecture.fixture.violation.scheduler;

import com.inkstone.architecture.fixture.violation.integration.payment.PaymentChannelTarget;

/** 违规（入口层）：scheduler 直接调用 integration 端口。 */
public class SchedulerUsingIntegration {
    PaymentChannelTarget channel;
}
