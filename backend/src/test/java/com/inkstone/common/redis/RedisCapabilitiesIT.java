package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.id.BizNoGenerator;
import com.inkstone.common.id.BizNoType;
import com.inkstone.common.security.GuestAllowed;
import com.inkstone.common.web.ClientIpResolver;
import com.inkstone.support.IntegrationTestBase;
import io.lettuce.core.resource.ClientResources;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** common/redis 各能力在真实 Redis 上的行为，以及依赖它们的通用 IP 限流与 Idempotency-Key（test profile）。 */
@AutoConfigureMockMvc
@Import(RedisCapabilitiesIT.IdempotencyTestController.class)
// IntegrationTestBase 把通用 IP 限流放大到不影响其他集成测试；本类验证限流本身，显式设回 test 环境的 600（api.md 1.14）
@TestPropertySource(
        properties = {
            "inkstone.test-support.token=" + RedisCapabilitiesIT.TOKEN,
            "inkstone.rate-limit.general.ip-per-minute=600"
        })
class RedisCapabilitiesIT extends IntegrationTestBase {

    static final String TOKEN = "it-test-support-token";

    private static final String MISSING_API = "/api/v1/common/__it-missing";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private RateLimiter rateLimiter;

    @Autowired
    private BizNoGenerator bizNoGenerator;

    @Autowired
    private KeyValueCache cache;

    @Autowired
    private SessionCache sessionCache;

    @Autowired
    private PresenceRegistry presenceRegistry;

    @Autowired
    private PushBroadcaster pushBroadcaster;

    @Autowired
    private RedisKeys keys;

    @Autowired
    private RedisFailover failover;

    @Autowired
    private IdempotencyTestController controller;

    @Autowired
    private IdempotencyStore idempotencyStore;

    @Autowired
    private ClientResources clientResources;

    @Autowired
    private RedisConnectionFactory connectionFactory;

    /** 本次运行已用过的 IP：保证同一用例内各来源互不相同。 */
    private final Set<String> usedIps = new HashSet<>();

    /**
     * 取一个本次运行未用过的 IP（198.18.0.0/15 测试网段，由 UUID 派生），并删除其通用限流计数，避免与 60 秒内的上次运行共用计数。
     */
    private String uniqueIp() {
        String ip;
        do {
            UUID uuid = UUID.randomUUID();
            int bits = (int) (uuid.getLeastSignificantBits() & 0x1FFFF);
            ip = "198." + (18 + (bits >> 16)) + "." + ((bits >> 8) & 0xFF) + "." + (bits & 0xFF);
        } while (!usedIps.add(ip));
        redis.delete(keys.key("rl", "general", ip));
        return ip;
    }

    @Test
    @DisplayName(
            "api.md 1.14 通用 IP 限流：同一 IP 第 601 次返回 HTTP 429 + 42901；伪造 X-Forwarded-For / 不带令牌的 X-Test-Client-IP 不影响")
    void generalIpRateLimit() throws Exception {
        String ip = uniqueIp();
        for (int i = 1; i <= 600; i++) {
            mockMvc.perform(get(MISSING_API).header(ClientIpResolver.REAL_IP_HEADER, ip))
                    .andExpect(status().isNotFound());
        }
        mockMvc.perform(get(MISSING_API).header(ClientIpResolver.REAL_IP_HEADER, ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(42901))
                .andExpect(jsonPath("$.message").value("操作太频繁，请稍后再试"))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.request_id").isNotEmpty());

        mockMvc.perform(get(MISSING_API)
                        .header(ClientIpResolver.REAL_IP_HEADER, ip)
                        .header("X-Forwarded-For", uniqueIp()))
                .andExpect(status().isTooManyRequests());
        mockMvc.perform(get(MISSING_API)
                        .header(ClientIpResolver.REAL_IP_HEADER, ip)
                        .header(ClientIpResolver.TEST_CLIENT_IP_HEADER, uniqueIp()))
                .andExpect(status().isTooManyRequests());
        mockMvc.perform(get(MISSING_API)
                        .header(ClientIpResolver.REAL_IP_HEADER, ip)
                        .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, "wrong")
                        .header(ClientIpResolver.TEST_CLIENT_IP_HEADER, uniqueIp()))
                .andExpect(status().isTooManyRequests());

        // 其他来源不受影响；test profile 带有效令牌时 X-Test-Client-IP 作为来源 IP
        mockMvc.perform(get(MISSING_API).header(ClientIpResolver.REAL_IP_HEADER, uniqueIp()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(MISSING_API)
                        .header(ClientIpResolver.REAL_IP_HEADER, ip)
                        .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                        .header(ClientIpResolver.TEST_CLIENT_IP_HEADER, uniqueIp()))
                .andExpect(status().isNotFound());

        assertThat(redis.getExpire(keys.key("rl", "general", ip))).isBetween(1L, 60L);
    }

    @Test
    @DisplayName("api.md 1.8 声明的接口：同键返回首次结果并在 Redis 保存 10 分钟；未声明的写接口带非法头或不带头都正常处理且不产生占位键")
    void idempotencyKeyOnlyForDeclaredEndpoints() throws Exception {
        String key = UUID.randomUUID().toString();
        String first = postDeclared(key)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String second = postDeclared(key)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(jsonData(second)).isEqualTo(jsonData(first));
        assertThat(controller.executions).hasValue(1);
        String redisKey = "ink:test:idem:buyer:1:" + key;
        assertThat(redis.opsForValue().get(redisKey)).startsWith(RedisIdempotencyStore.DONE_PREFIX);
        assertThat(redis.getExpire(redisKey)).isBetween(1L, 600L);

        postDeclared("not-a-uuid")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("Idempotency-Key"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));

        Set<String> before = redis.keys("ink:test:idem:*");
        mockMvc.perform(post("/api/v1/buyer/__it/undeclared").header(IdempotencyKey.HEADER, "not-a-uuid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(post("/api/v1/buyer/__it/undeclared").header(IdempotencyKey.HEADER, UUID.randomUUID()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/buyer/__it/undeclared")).andExpect(status().isOk());
        assertThat(redis.keys("ink:test:idem:*")).isEqualTo(before);
    }

    @Test
    @DisplayName("architecture.md 3.9.4 test profile 下各能力生成的键都以 ink:test: 开头且全部带过期时间")
    void keysUseProfilePrefixAndTtl() {
        assertThat(rateLimiter.tryAcquire(keys.key("guide", "rl", "user", "it"), 10, Duration.ofSeconds(60)))
                .isTrue();
        String no = bizNoGenerator.next(BizNoType.AFTERSALE);
        assertThat(no).matches("SH\\d{16}");
        cache.put(keys.key("system", "param", "P-01"), "30", Duration.ofSeconds(60));
        assertThat(cache.get(keys.key("system", "param", "P-01"))).contains("30");
        sessionCache.put("digest-it", "{\"account_id\":1}");
        assertThat(sessionCache.get("digest-it")).contains("{\"account_id\":1}");
        presenceRegistry.heartbeat(keys.key("cs", "presence", "1"), "conn-1", Duration.ofSeconds(60));
        assertThat(presenceRegistry.isPresent(keys.key("cs", "presence", "1"))).isTrue();

        Set<String> all = redis.keys("*");
        assertThat(all).isNotEmpty().allSatisfy(key -> {
            assertThat(key).startsWith("ink:test:");
            // 按毫秒读：其他用例留下的 5 秒发号键可能不足 1 秒（按秒读为 0）或已在 KEYS 之后过期（-2）；-1 才是没有过期时间
            assertThat(redis.getExpire(key, TimeUnit.MILLISECONDS))
                    .as("TTL of %s", key)
                    .isNotEqualTo(-1L);
        });
        assertThat(all)
                .contains(
                        "ink:test:guide:rl:user:it",
                        "ink:test:system:param:P-01",
                        "ink:test:account:session:digest-it",
                        "ink:test:cs:presence:1");
        assertThat(redis.getExpire("ink:test:account:session:digest-it")).isBetween(1L, 60L);

        sessionCache.evict("digest-it");
        assertThat(sessionCache.get("digest-it")).isEmpty();
    }

    @Test
    @DisplayName("api.md 1.8 占位 TTL ≤ 60 秒，首次结果 TTL ≤ 600 秒且 > 60 秒；占位过期后不写入结果，同键再请求按新请求执行")
    void placeholderAndResultTtls() throws Exception {
        String key = keys.key("idem", "buyer", "1", UUID.randomUUID().toString());
        IdempotencyStore.Claim claim = idempotencyStore.claim(key);
        assertThat(claim.state()).isEqualTo(IdempotencyStore.State.ACQUIRED);
        assertThat(redis.getExpire(key)).isBetween(1L, 60L);

        idempotencyStore.complete(key, claim.token(), "{\"pay_no\":\"ZF-IT\"}");
        assertThat(redis.getExpire(key)).isGreaterThan(60L).isLessThanOrEqualTo(600L);
        assertThat(idempotencyStore.claim(key)).isEqualTo(IdempotencyStore.Claim.completed("{\"pay_no\":\"ZF-IT\"}"));

        String expiring = keys.key("idem", "buyer", "1", UUID.randomUUID().toString());
        IdempotencyStore.Claim expired = idempotencyStore.claim(expiring);
        assertThat(expired.state()).isEqualTo(IdempotencyStore.State.ACQUIRED);
        expireNow(expiring);
        idempotencyStore.complete(expiring, expired.token(), "{\"pay_no\":\"late\"}");
        assertThat(redis.hasKey(expiring)).isFalse();
        assertThat(idempotencyStore.claim(expiring).state()).isEqualTo(IdempotencyStore.State.ACQUIRED);
    }

    @Test
    @DisplayName(
            "api.md 1.8 占位属于本请求：A 的占位过期、B 重新占位后，A 完成不覆盖 B 的占位、A 失败不删除 B 的占位；B 照常写入首次结果；" + "占位值以 P 开头、两次占位的 token 不同")
    void placeholderBelongsToItsRequest() throws Exception {
        String key = keys.key("idem", "buyer", "1", UUID.randomUUID().toString());
        IdempotencyStore.Claim a = idempotencyStore.claim(key);
        assertThat(a.state()).isEqualTo(IdempotencyStore.State.ACQUIRED);
        assertThat(redis.opsForValue().get(key)).isEqualTo(RedisIdempotencyStore.IN_PROGRESS_PREFIX + a.token());
        expireNow(key);

        IdempotencyStore.Claim b = idempotencyStore.claim(key);
        assertThat(b.state()).isEqualTo(IdempotencyStore.State.ACQUIRED);
        assertThat(b.token()).isNotBlank().isNotEqualTo(a.token());
        String bPlaceholder = redis.opsForValue().get(key);
        assertThat(bPlaceholder)
                .startsWith(RedisIdempotencyStore.IN_PROGRESS_PREFIX)
                .endsWith(b.token());

        idempotencyStore.complete(key, a.token(), "{\"pay_no\":\"from-a\"}");
        assertThat(redis.opsForValue().get(key)).isEqualTo(bPlaceholder);
        assertThat(redis.getExpire(key)).isBetween(1L, 60L);
        assertThat(idempotencyStore.claim(key).state()).isEqualTo(IdempotencyStore.State.IN_PROGRESS);

        idempotencyStore.release(key, a.token());
        assertThat(redis.opsForValue().get(key)).isEqualTo(bPlaceholder);

        idempotencyStore.complete(key, b.token(), "{\"pay_no\":\"from-b\"}");
        assertThat(idempotencyStore.claim(key)).isEqualTo(IdempotencyStore.Claim.completed("{\"pay_no\":\"from-b\"}"));
        assertThat(redis.getExpire(key)).isGreaterThan(60L).isLessThanOrEqualTo(600L);

        // 首次结果写入后，持有旧 token 的删除也不生效
        idempotencyStore.release(key, b.token());
        assertThat(redis.opsForValue().get(key))
                .isEqualTo(RedisIdempotencyStore.DONE_PREFIX + "{\"pay_no\":\"from-b\"}");

        String released = keys.key("idem", "buyer", "1", UUID.randomUUID().toString());
        IdempotencyStore.Claim own = idempotencyStore.claim(released);
        idempotencyStore.release(released, own.token());
        assertThat(redis.hasKey(released)).isFalse();
    }

    @Test
    @DisplayName("architecture.md 3.9.4 Lettuce 重连退避作用于 Boot 自动配置的 ClientResources，连接工厂使用的正是该实例（未自建）")
    void lettuceUsesAutoConfiguredClientResourcesWithBackoff() {
        assertThat(clientResources.reconnectDelay()).isInstanceOf(LettuceReconnectDelay.class);
        assertThat(connectionFactory)
                .isInstanceOfSatisfying(
                        LettuceConnectionFactory.class,
                        factory -> assertThat(factory.getClientConfiguration().getClientResources())
                                .containsSame(clientResources));
    }

    /** 让键立即过期（沿用 50 毫秒写法），等到它确实消失（最长 5 秒）。 */
    private void expireNow(String key) throws InterruptedException {
        redis.expire(key, Duration.ofMillis(50));
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (Boolean.TRUE.equals(redis.hasKey(key)) && System.nanoTime() < deadline) {
            Thread.sleep(20);
        }
        assertThat(redis.hasKey(key)).isFalse();
    }

    @Test
    @DisplayName("CR-T-006 问题 2 真实 Redis 返回 WRONGTYPE（Lua 脚本内）时原样抛出，不切到降级实现")
    void commandErrorDoesNotFailOver() {
        String key = keys.key("rl", "it-wrongtype", UUID.randomUUID().toString());
        redis.opsForValue().set(key, "not-a-zset", Duration.ofSeconds(60));

        assertThatThrownBy(() -> rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60)))
                .isInstanceOf(DataAccessException.class)
                .rootCause()
                .hasMessageContaining("WRONGTYPE");
        assertThat(failover.isDown()).isFalse();
    }

    @Test
    @DisplayName("Redis 能力：滑动窗口限流、在线登记宽限、Pub/Sub 经 Redis 投递给订阅者")
    void capabilitiesOnRedis() throws Exception {
        String rlKey = keys.key("rl", "it", UUID.randomUUID().toString());
        assertThat(List.of(
                        rateLimiter.tryAcquire(rlKey, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(rlKey, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(rlKey, 2, Duration.ofSeconds(60))))
                .containsExactly(true, true, false);

        String presenceKey = keys.key("cs", "presence", UUID.randomUUID().toString());
        presenceRegistry.heartbeat(presenceKey, "c1", Duration.ofSeconds(60));
        presenceRegistry.leave(presenceKey, "c1", Duration.ofMillis(300));
        assertThat(presenceRegistry.isPresent(presenceKey)).isTrue();
        Thread.sleep(400);
        assertThat(presenceRegistry.isPresent(presenceKey)).isFalse();

        String channel = keys.key("ws", "push");
        List<String> received = new CopyOnWriteArrayList<>();
        pushBroadcaster.subscribe(channel, received::add);
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (received.isEmpty() && System.nanoTime() < deadline) {
            redis.convertAndSend(channel, "via-redis");
            Thread.sleep(100);
        }
        assertThat(received).contains("via-redis");
    }

    private ResultActions postDeclared(String key) throws Exception {
        return mockMvc.perform(post("/api/v1/buyer/__it/declared").header(IdempotencyKey.HEADER, key));
    }

    private static String jsonData(String body) {
        return body.substring(body.indexOf("\"data\""), body.indexOf("\"request_id\""));
    }

    record PayResult(String payNo, int seq) {}

    /** 模拟一个声明了 Idempotency-Key 的接口与一个未声明的写接口。 */
    @RestController
    static class IdempotencyTestController {

        final AtomicInteger executions = new AtomicInteger();

        @Autowired
        private IdempotentExecutor executor;

        @GuestAllowed
        @PostMapping("/api/v1/buyer/__it/declared")
        PayResult declared(IdempotencyKey idempotencyKey) {
            return executor.execute(
                    "buyer",
                    1L,
                    idempotencyKey,
                    PayResult.class,
                    () -> new PayResult("ZF-IT", executions.incrementAndGet()));
        }

        @GuestAllowed
        @PostMapping("/api/v1/buyer/__it/undeclared")
        PayResult undeclared() {
            return new PayResult("none", 0);
        }
    }
}
