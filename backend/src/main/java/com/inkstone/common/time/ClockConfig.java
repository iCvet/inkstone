package com.inkstone.common.time;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 所有「当前时间」都从注入的 Clock 取（coding-standards 5-11）。 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    @Bean
    public Clock clock() {
        return BeijingTime.systemClock();
    }
}
