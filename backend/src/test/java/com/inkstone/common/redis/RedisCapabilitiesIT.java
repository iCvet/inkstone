package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.id.BizNoGenerator;
import com.inkstone.common.id.BizNoType;
import com.inkstone.support.IntegrationTestBase;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** common/redis 各能力在真实 Redis 上的行为，以及依赖它们的 Idempotency-Key（test profile）。 */
@AutoConfigureMockMvc
@Import(RedisCapabilitiesIT.IdempotencyTestController.class)
class RedisCapabilitiesIT extends IntegrationTestBase {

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
    private IdempotencyTestController controller;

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
            assertThat(redis.getExpire(key)).as("TTL of %s", key).isPositive();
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

        @PostMapping("/api/v1/buyer/__it/declared")
        PayResult declared(IdempotencyKey idempotencyKey) {
            return executor.execute(
                    "buyer",
                    1L,
                    idempotencyKey,
                    PayResult.class,
                    () -> new PayResult("ZF-IT", executions.incrementAndGet()));
        }

        @PostMapping("/api/v1/buyer/__it/undeclared")
        PayResult undeclared() {
            return new PayResult("none", 0);
        }
    }
}
