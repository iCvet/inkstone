package com.inkstone.architecture.fixture.violation.payment.consumer;

import com.inkstone.architecture.fixture.violation.integration.payment.PaymentChannelTarget;

/** 违规（入口层）：consumer 直接调用 integration 端口。 */
public class ConsumerUsingIntegration {
    PaymentChannelTarget channel;
}
