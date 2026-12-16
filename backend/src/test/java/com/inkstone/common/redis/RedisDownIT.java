package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.github.dockerjava.api.exception.NotModifiedException;
import com.inkstone.common.id.BizNoGenerator;
import com.inkstone.common.id.BizNoType;
import com.inkstone.support.ContainerImages;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.Poll;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.autoconfigure.DataRedisConnectionDetails;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Redis 停止时的降级与健康检查（coding-standards 8.3-13、architecture.md 3.9.1 / 6.3，tasks.md T-006 / T-007 DoD）：本上下文的 Redis
 * 换成独立容器（端口固定，停止再启动后不变；不影响其他集成测试共用的容器），经应用的真实装配：先确认走 Redis，再停止容器，断言发号
 * （并发不重复）、限流、幂等兜底、缓存、在线登记与推送、买家登录态都能工作；停机期间反复请求 {@code /actuator/health} 为 200、{@code redis}
 * DEGRADED，重启后 UP。
 *
 * <p>日志断言覆盖全部 logger（不只应用代码）：从停止前到恢复，应用对该故障只记 1 条 WARN、恢复 1 条 INFO，没有 Boot 健康指标的 WARN，
 * 也没有其他应用 WARN / ERROR；Lettuce {@code ConnectionWatchdog} 的重连 WARN 按 5→60 秒退避有界（≤ ⌈停机秒数 / 60⌉ + 4）。测试方法
 * 按顺序执行，最后一个重启 Redis。
 */
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RedisDownIT extends IntegrationTestBase {

    private static final int REDIS_PORT = freePort();
    private static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse(ContainerImages.REDIS)).withExposedPorts(6379);

    static {
        REDIS.setPortBindings(List.of(REDIS_PORT + ":6379"));
        REDIS.start();
    }

    /**
     * 本上下文的 Redis 连接信息指向独立容器。只换连接信息、连接工厂与 Lettuce {@code ClientResources} 仍由 Boot 自动配置（超时同
     * {@code application.yml}），因而应用了 Lettuce 重连退避（architecture.md 3.9.4）。
     */
    @TestBean
    private DataRedisConnectionDetails redisConnectionDetails;

    static DataRedisConnectionDetails redisConnectionDetails() {
        return new DataRedisConnectionDetails() {
            @Override
            public Standalone getStandalone() {
                return Standalone.of(REDIS.getHost(), REDIS_PORT);
            }
        };
    }

    /** 停止 Redis 与重新启动它的时刻（{@code System.nanoTime()}），用于按停机时长核对 Lettuce 重连日志条数。 */
    private static long stoppedAtNanos;

    private static long restartedAtNanos;

    /** 停止 Redis 之前登录的买家会话（已进入缓存）。 */
    private Cookie sessionBeforeStop;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private RedisKeys keys;

    @Autowired
    private RedisFailover failover;

    @Autowired
    private RateLimiter rateLimiter;

    @Autowired
    private IdempotentExecutor idempotentExecutor;

    @Autowired
    private BizNoGenerator bizNoGenerator;

    @Autowired
    private KeyValueCache cache;

    @Autowired
    private PresenceRegistry presence;

    @Autowired
    private PushBroadcaster push;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeAll
    void confirmRedisInUseThenStopIt() throws Exception {
        assertThat(bizNoGenerator.next(BizNoType.ORDER)).matches("\\d{16}");
        assertThat(redis.keys("ink:" + keys.env() + ":bizno:ORDER:*")).isNotEmpty();
        assertThat(failover.isDown()).isFalse();
        mockMvc.perform(get("/actuator/health"))
                .andExpect(jsonPath("$.components.redis.status").value("UP"));
        sessionBeforeStop = login("13800000020");
        mockMvc.perform(get("/api/v1/buyer/account/me").cookie(sessionBeforeStop))
                .andExpect(jsonPath("$.data.is_logged_in").value(true));
        assertThat(redis.keys("ink:" + keys.env() + ":account:session:*")).isNotEmpty();

        logs.start();
        root.addAppender(logs);
        REDIS.getDockerClient().stopContainerCmd(REDIS.getContainerId()).exec();
        stoppedAtNanos = System.nanoTime();
    }

    @AfterAll
    void restoreAndRelease() {
        root.detachAppender(logs);
        startRedis();
        REDIS.stop();
    }

    @Test
    @Order(1)
    @DisplayName("coding-standards 8.3-13 Redis 停止：并发发号不重复、格式正确，切换到进程内计数")
    void bizNoUniqueUnderConcurrencyWhenRedisDown() throws Exception {
        int threads = 8;
        int perThread = 25;
        Set<String> numbers = ConcurrentHashMap.newKeySet();
        AtomicInteger total = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int t = 0; t < threads; t++) {
                Callable<Void> task = () -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        numbers.add(bizNoGenerator.next(BizNoType.PAYMENT));
                        total.incrementAndGet();
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }
        assertThat(total).hasValue(threads * perThread);
        assertThat(numbers).hasSize(threads * perThread).allMatch(no -> no.matches("ZF\\d{14}(0[1-9]|[1-9]\\d)"));
        assertThat(failover.isDown()).isTrue();
    }

    @Test
    @Order(2)
    @DisplayName("coding-standards 8.3-13 Redis 停止：限流降级为进程内计数，仍按门限放行 / 拒绝")
    void rateLimitFallsBackToLocal() {
        String key = keys.key("rl", "general", "203.0.113.77");
        assertThat(List.of(
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60))))
                .containsExactly(true, true, false);
    }

    @Test
    @Order(3)
    @DisplayName("api.md 1.8 Redis 停止：跳过幂等键检查照常执行（由业务约束兜底），不报错")
    void idempotencySkippedWhenRedisDown() {
        IdempotencyKey key = new IdempotencyKey("0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b");
        AtomicInteger executions = new AtomicInteger();
        idempotentExecutor.execute("buyer", 1, key, Integer.class, executions::incrementAndGet);
        idempotentExecutor.execute("buyer", 1, key, Integer.class, executions::incrementAndGet);
        assertThat(executions).hasValue(2);
    }

    @Test
    @Order(4)
    @DisplayName("architecture.md 3.9.1 Redis 停止：缓存总是未命中（直接查库），在线登记与推送退化为本实例")
    void cachePresenceAndPushFallBack() {
        String cacheKey = keys.key("system", "param", "P-01");
        cache.put(cacheKey, "30", Duration.ofSeconds(60));
        assertThat(cache.get(cacheKey)).isEmpty();

        String presenceKey = keys.key("cs", "presence", "9");
        presence.heartbeat(presenceKey, "c1", Duration.ofSeconds(60));
        assertThat(presence.isPresent(presenceKey)).isTrue();

        List<String> received = new ArrayList<>();
        String channel = keys.key("ws", "push");
        long start = System.nanoTime();
        push.subscribe(channel, received::add);
        // 监听容器在连接被拒绝时会在调用线程上无限重试，订阅必须不被它卡住（CR-T-006 问题 1）
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(500));
        push.publish(channel, "local-only");
        assertThat(received).containsExactly("local-only");
    }

    @Test
    @Order(5)
    @DisplayName("T-011 DoD / coding-standards 8.3-13 Redis 停止：停止前的会话仍有效，验证码登录、退出照常可用")
    void sessionsWorkWhenRedisDown() throws Exception {
        for (Cookie session : List.of(sessionBeforeStop, login("13800000021"))) {
            mockMvc.perform(get("/api/v1/buyer/account/me").cookie(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.is_logged_in").value(true));
            mockMvc.perform(post("/api/v1/buyer/auth/logout").cookie(session)).andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/buyer/account/me").cookie(session))
                    .andExpect(jsonPath("$.data.is_logged_in").value(false));
        }
    }

    @Test
    @Order(6)
    @DisplayName("architecture.md 6.3 Redis 停止期间反复请求健康端点：200、redis DEGRADED；恢复后 UP；全程应用只记 1 条 WARN、1 条 INFO，"
            + "没有 Boot 健康指标的 WARN")
    void healthStaysUpWhileRedisDownAndLogsOnce() throws Exception {
        // ≥ 6 次，跨过 retry-interval（5 秒），其间至少一次到期探测
        for (int i = 0; i < 8; i++) {
            mockMvc.perform(get("/actuator/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components.redis.status").value("DEGRADED"))
                    .andExpect(jsonPath("$.components.redis.details.error").isString());
            Thread.sleep(1_000);
        }
        assertThat(events(Level.WARN, RedisFailover.class.getName())).hasSize(1);

        startRedis();
        // Lettuce 重连退避上限 60 秒（architecture.md 3.9.4）：恢复后最长约 60 秒 + 一次 2 秒命令超时才重新连上
        Poll.until(Duration.ofSeconds(90), "redis health UP after restart", () -> {
            try {
                mockMvc.perform(get("/actuator/health"))
                        .andExpect(jsonPath("$.components.redis.status").value("UP"));
                return true;
            } catch (AssertionError notYet) {
                return false;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        assertThat(failover.isDown()).isFalse();

        // 全部 logger：应用的降级状态只记 1 条 WARN、1 条 INFO
        assertThat(events(Level.WARN, RedisFailover.class.getName()))
                .singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .startsWith("redis unavailable, switching to in-process fallback");
        assertThat(events(Level.INFO, RedisFailover.class.getName()))
                .singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .isEqualTo("redis recovered, switching back from in-process fallback");
        // 推送订阅（T-006）有自己的恢复状态，各至多 1 条（见开发说明遗留问题）
        assertThat(events(Level.WARN, RedisPushBroadcaster.class.getName())).hasSizeLessThanOrEqualTo(1);
        assertThat(events(Level.INFO, RedisPushBroadcaster.class.getName())).hasSizeLessThanOrEqualTo(1);
        // 没有 Boot 健康指标或其他 Spring 组件的 WARN / ERROR，也没有其他应用 WARN / ERROR；第三方只有 Lettuce 自身的重连日志
        // （不调级别、不过滤，architecture.md 6.3 登记例外）
        assertThat(snapshot())
                .filteredOn(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .extracting(ILoggingEvent::getLoggerName)
                .allMatch(name -> name.equals(RedisFailover.class.getName())
                        || name.equals(RedisPushBroadcaster.class.getName())
                        || name.startsWith("io.lettuce.core.protocol."));
        assertThat(events(Level.ERROR, "")).isEmpty();

        // Lettuce 重连退避 5→60 秒（coding-standards 7.2-8）：ConnectionWatchdog 的 WARN ≤ ⌈停机秒数 / 60⌉ + 4
        long downSeconds = Duration.ofNanos(restartedAtNanos - stoppedAtNanos).toSeconds() + 1;
        assertThat(events(Level.WARN, "io.lettuce.core.protocol.ConnectionWatchdog"))
                .as("ConnectionWatchdog WARN while redis was down for %d s", downSeconds)
                .hasSizeLessThanOrEqualTo((int) ((downSeconds + 59) / 60) + 4);
    }

    /** 经接口获取演示验证码并登录，返回会话 Cookie。 */
    private Cookie login(String phone) throws Exception {
        // 时钟是真实的：不清理时，复用同一个库重跑会得到 10001 / 10002
        jdbc.update("DELETE FROM acc_sms_code WHERE phone = ?", phone);
        String sent = mockMvc.perform(post("/api/v1/buyer/auth/sms-codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"purpose\":\"BUYER_LOGIN\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String code = JsonPath.read(sent, "$.data.demo_code");
        return mockMvc.perform(post("/api/v1/buyer/auth/sms-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"%s\",\"code\":\"%s\",\"agree_terms\":true}".formatted(phone, code)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("INK_B_SID");
    }

    private List<ILoggingEvent> events(Level level, String loggerPrefix) {
        return snapshot().stream()
                .filter(e -> e.getLevel() == level)
                .filter(e -> e.getLoggerName().startsWith(loggerPrefix))
                .toList();
    }

    private List<ILoggingEvent> snapshot() {
        synchronized (logs) {
            return List.copyOf(logs.list);
        }
    }

    private static void startRedis() {
        try {
            REDIS.getDockerClient().startContainerCmd(REDIS.getContainerId()).exec();
            restartedAtNanos = System.nanoTime();
        } catch (NotModifiedException alreadyRunning) {
            // 已在运行
        }
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
