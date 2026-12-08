package com.inkstone.common.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.support.IntegrationTestBase;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Redis / RabbitMQ 不可用时的健康状态（architecture.md 6.3，CR-T-001 问题 3）：把 Redis 连接工厂与 RabbitMQ 模板换成指向本机
 * 空闲端口的真实客户端（连接被拒绝），经真实的健康端点与状态聚合配置断言「组件 DEGRADED、整体 UP、HTTP 200」。
 *
 * <p>不使用 Mockito（RISK-09 ①，CR-T-001 问题 13）：Mockito 的 inline mock maker 初始化时要把引导 jar 写到
 * {@code java.io.tmpdir} 并追加到启动类路径，该路径含非 ASCII 字符时在 Windows 上失败；而 argLine 把临时目录设成了构建目录，
 * 于是仓库检出路径含中文时本测试无法启动。改用真实客户端后不再依赖临时目录，也更接近真实故障。
 */
@AutoConfigureMockMvc
class HealthDegradedIT extends IntegrationTestBase {

    private static final int UNREACHABLE_PORT = freePort();

    @Autowired
    private MockMvc mockMvc;

    @TestBean
    private LettuceConnectionFactory redisConnectionFactory;

    @TestBean
    private RabbitTemplate rabbitTemplate;

    static LettuceConnectionFactory redisConnectionFactory() {
        LettuceConnectionFactory factory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration("127.0.0.1", UNREACHABLE_PORT),
                LettuceClientConfiguration.builder()
                        .commandTimeout(Duration.ofSeconds(1))
                        .build());
        return factory;
    }

    static RabbitTemplate rabbitTemplate() {
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory("127.0.0.1", UNREACHABLE_PORT);
        connectionFactory.setConnectionTimeout(1000);
        return new RabbitTemplate(connectionFactory);
    }

    @Test
    @DisplayName("architecture.md 6.3 Redis / RabbitMQ 不可用：组件 DEGRADED，整体 UP，HTTP 200")
    void healthStaysUpWhenRedisAndRabbitUnavailable() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.redis.status").value("DEGRADED"))
                .andExpect(jsonPath("$.components.redis.details.error", containsString("RedisConnectionFailure")))
                .andExpect(jsonPath("$.components.rabbit.status").value("DEGRADED"))
                .andExpect(jsonPath("$.components.rabbit.details.error", containsString("AmqpConnectException")));
    }

    /** 取一个本机空闲端口后立即释放：之后连接它会被拒绝。 */
    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
