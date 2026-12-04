package com.inkstone.common.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.support.IntegrationTestBase;
import java.net.ConnectException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Redis / RabbitMQ 不可用时的健康状态（architecture.md 6.3，CR-T-001 问题 3）：连接工厂与模板替换为连接失败的替身，
 * 经真实的健康端点与状态聚合配置断言「组件 DEGRADED、整体 UP、HTTP 200」。
 */
@AutoConfigureMockMvc
class HealthDegradedIT extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LettuceConnectionFactory redisConnectionFactory;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void dependenciesUnreachable() {
        given(redisConnectionFactory.getConnection())
                .willThrow(new RedisConnectionFailureException("Connection refused"));
        given(rabbitTemplate.execute(any()))
                .willThrow(new AmqpConnectException(new ConnectException("Connection refused")));
    }

    @Test
    @DisplayName("architecture.md 6.3 Redis / RabbitMQ 不可用：组件 DEGRADED，整体 UP，HTTP 200")
    void healthStaysUpWhenRedisAndRabbitUnavailable() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.redis.status").value("DEGRADED"))
                .andExpect(jsonPath("$.components.rabbit.status").value("DEGRADED"));
    }
}
