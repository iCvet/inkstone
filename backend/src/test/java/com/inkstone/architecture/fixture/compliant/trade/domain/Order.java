package com.inkstone.architecture.fixture.compliant.trade.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Order {
    BigDecimal payAmount;
    BigDecimal price;
    OffsetDateTime paidAt;
}
