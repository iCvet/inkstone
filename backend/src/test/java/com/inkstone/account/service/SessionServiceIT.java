package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.Session;
import com.inkstone.account.mapper.SessionMapper;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.redis.KeyValueCache;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.redis.SessionCache;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.common.security.SessionLookup;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.convention.TestBean;
import tools.jackson.databind.json.JsonMapper;

/** 会话的建立、查询、缓存与退出（architecture.md 6.1、database.md 4.4）。 */
class SessionServiceIT extends IntegrationTestBase {

    private static final String START = "2026-11-21T14:35:00";
    private static final LocalDateTime T0 = LocalDateTime.parse(START);
    private static final Duration ONE_DAY = Duration.ofHours(24);

    private static final MutableClock CLOCK = MutableClock.at(START);

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private SessionService sessionService;

    @Autowired
    private SessionCache cache;

    @Autowired
    private SessionMapper mapper;

    @Autowired
    private JsonMapper jsonMapper;

    private OpenedSession openBuyerSession() {
        CLOCK.setTo(START);
        return sessionService.open(OperatorType.BUYER, 7, LoginMethod.SMS, false, ONE_DAY, null);
    }

    private SessionLookup resolve(String digest) {
        return sessionService.resolve(OperatorType.BUYER, digest, true);
    }

    /** 商家后台会话：空闲 2 小时、绝对 24 小时；返回令牌摘要。 */
    private String openMerchantSession() {
        CLOCK.setTo(START);
        return SecureTokens.digest(sessionService
                .open(OperatorType.MERCHANT, 7, LoginMethod.PASSWORD, false, ONE_DAY, Duration.ofHours(2))
                .token());
    }

    private SessionLookup resolveMerchant(String digest, boolean refreshActivity) {
        return sessionService.resolve(OperatorType.MERCHANT, digest, refreshActivity);
    }

    @Test
    @DisplayName("NFR-006 只存令牌摘要；令牌每次不同；toString 不含令牌")
    void storesDigestOnly() {
        OpenedSession opened = openBuyerSession();
        String digest = SecureTokens.digest(opened.token());
        Session row = sessionService.find(digest).orElseThrow();
        assertThat(row.getTokenHash()).hasSize(64).doesNotContain(opened.token());
        assertThat(row.getExpiresAt()).isEqualTo(opened.expiresAt()).isEqualTo(T0.plusHours(24));
        assertThat(row.getIdleTimeoutMinutes()).isNull();
        assertThat(opened.toString()).doesNotContain(opened.token());
        assertThat(openBuyerSession().token()).hasSize(43).isNotEqualTo(opened.token());
    }

    @Test
    @DisplayName("T-011 DoD OperatorType.SYSTEM 不得作为会话账号类型")
    void rejectsSystemAccountType() {
        assertThatThrownBy(
                        () -> sessionService.open(OperatorType.SYSTEM, 1, LoginMethod.PASSWORD, false, ONE_DAY, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = OperatorType.class,
            names = {"BUYER", "MERCHANT", "OPS"})
    @DisplayName("会话只在本账号类型的端有效：其他端按不存在处理")
    void accountTypeIsolation(OperatorType type) {
        CLOCK.setTo(START);
        String digest = SecureTokens.digest(sessionService
                .open(type, 7, LoginMethod.SMS, false, ONE_DAY, null)
                .token());
        // 查两遍：第一遍未命中缓存、第二遍命中
        for (int i = 0; i < 2; i++) {
            for (OperatorType client :
                    new OperatorType[] {OperatorType.BUYER, OperatorType.MERCHANT, OperatorType.OPS}) {
                SessionLookup expected = client == type
                        ? new SessionLookup.Active(new CurrentUser(type, 7, digest))
                        : new SessionLookup.NotFound();
                assertThat(sessionService.resolve(client, digest, true)).isEqualTo(expected);
            }
        }
    }

    @Test
    @DisplayName("到绝对过期时刻起会话过期（命中缓存时也一样）")
    void expiresAtDeadline() {
        String digest = SecureTokens.digest(openBuyerSession().token());
        CLOCK.setTo("2026-11-22T14:34:59");
        assertThat(resolve(digest)).isInstanceOf(SessionLookup.Active.class);
        assertThat(cache.get(digest)).isPresent();
        CLOCK.setTo("2026-11-22T14:35:00");
        assertThat(resolve(digest)).isInstanceOf(SessionLookup.Expired.class);
    }

    @Test
    @DisplayName("最后活跃时刻最多每 60 秒落库一次")
    void touchesAtMostOncePerMinute() {
        String digest = SecureTokens.digest(openBuyerSession().token());
        CLOCK.advance(Duration.ofSeconds(59));
        resolve(digest);
        assertThat(sessionService.find(digest).orElseThrow().getLastActiveAt()).isEqualTo(T0);
        CLOCK.advance(Duration.ofSeconds(1));
        resolve(digest);
        assertThat(sessionService.find(digest).orElseThrow().getLastActiveAt()).isEqualTo(T0.plusSeconds(60));
        CLOCK.advance(Duration.ofSeconds(59));
        resolve(digest);
        assertThat(sessionService.find(digest).orElseThrow().getLastActiveAt()).isEqualTo(T0.plusSeconds(60));
    }

    @Test
    @DisplayName("REQ-002 规则 5 后台会话：落库无操作超时 120 分钟；2 小时内有主动请求即续期，满 2 小时无操作起过期（命中缓存时也一样）")
    void idleTimeoutWithActivity() {
        String digest = openMerchantSession();
        assertThat(sessionService.find(digest).orElseThrow().getIdleTimeoutMinutes())
                .isEqualTo(120);
        CLOCK.setTo("2026-11-21T15:35:00");
        assertThat(resolveMerchant(digest, true)).isInstanceOf(SessionLookup.Active.class);
        assertThat(sessionService.find(digest).orElseThrow().getLastActiveAt()).isEqualTo(T0.plusHours(1));

        CLOCK.setTo("2026-11-21T17:34:59");
        assertThat(resolveMerchant(digest, false)).isInstanceOf(SessionLookup.Active.class);
        assertThat(cache.get(digest)).isPresent();
        CLOCK.setTo("2026-11-21T17:35:00");
        assertThat(resolveMerchant(digest, false)).isInstanceOf(SessionLookup.Expired.class);
        assertThat(resolveMerchant(digest, true)).isInstanceOf(SessionLookup.Expired.class);
    }

    @Test
    @DisplayName("REQ-002-AC3 后台请求（不刷新活跃时刻）不续期：期间只有后台请求，登录满 2 小时即过期")
    void backgroundRequestsDoNotExtendIdle() {
        String digest = openMerchantSession();
        for (int minutes = 1; minutes < 120; minutes += 7) {
            CLOCK.setTo(START);
            CLOCK.advance(Duration.ofMinutes(minutes));
            assertThat(resolveMerchant(digest, false)).isInstanceOf(SessionLookup.Active.class);
        }
        assertThat(sessionService.find(digest).orElseThrow().getLastActiveAt()).isEqualTo(T0);
        CLOCK.setTo("2026-11-21T16:35:00");
        assertThat(resolveMerchant(digest, false)).isInstanceOf(SessionLookup.Expired.class);
    }

    @Test
    @DisplayName("后台会话绝对时长 24 小时：一直有操作也在登录 24 小时起过期")
    void idleSessionStillExpiresAtDeadline() {
        String digest = openMerchantSession();
        for (int hours = 1; hours < 24; hours++) {
            CLOCK.setTo(START);
            CLOCK.advance(Duration.ofHours(hours));
            assertThat(resolveMerchant(digest, true)).isInstanceOf(SessionLookup.Active.class);
        }
        CLOCK.setTo("2026-11-22T14:35:00");
        assertThat(resolveMerchant(digest, true)).isInstanceOf(SessionLookup.Expired.class);
    }

    @Test
    @DisplayName("无操作超时只接受正的整分钟")
    void rejectsInvalidIdleTimeout() {
        for (Duration idle : new Duration[] {Duration.ZERO, Duration.ofSeconds(90), Duration.ofMinutes(-1)}) {
            assertThatThrownBy(
                            () -> sessionService.open(OperatorType.OPS, 1, LoginMethod.PASSWORD, false, ONE_DAY, idle))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("退出：同时删除会话行与缓存，立即失效；重复退出不报错")
    void closeRemovesRowAndCache() {
        String digest = SecureTokens.digest(openBuyerSession().token());
        resolve(digest);
        assertThat(cache.get(digest)).isPresent();

        sessionService.close(digest);
        assertThat(cache.get(digest)).isEmpty();
        assertThat(sessionService.find(digest)).isEmpty();
        assertThat(resolve(digest)).isInstanceOf(SessionLookup.NotFound.class);
        sessionService.close(digest);
    }

    @Test
    @DisplayName("会话行已删除而缓存残留（退出与回填缓存并发）：到下一次落库活跃时刻即发现并清除，不会续期")
    void staleCacheDoesNotOutliveRow() {
        String digest = SecureTokens.digest(openBuyerSession().token());
        CLOCK.advance(Duration.ofSeconds(30));
        resolve(digest);
        mapper.deleteById(sessionService.find(digest).orElseThrow().getId());

        CLOCK.advance(Duration.ofSeconds(30));
        assertThat(resolve(digest)).isInstanceOf(SessionLookup.NotFound.class);
        assertThat(cache.get(digest)).isEmpty();
    }

    @Test
    @DisplayName("缓存内容无法解析时回源数据库")
    void unreadableCacheFallsBackToDatabase() {
        String digest = SecureTokens.digest(openBuyerSession().token());
        cache.put(digest, "not json");
        assertThat(resolve(digest)).isInstanceOf(SessionLookup.Active.class);
    }

    @Test
    @DisplayName("退出时 Redis 删除缓存失败（停顿、降级窗口）：原令牌立即失效，Redis 恢复后也不再有效")
    void closedSessionStaysClosedWhenEvictFails() {
        FakeCache fake = new FakeCache();
        SessionService service = serviceWith(fake);
        String digest = SecureTokens.digest(openBuyerSession().token());
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.Active.class);

        fake.isEvictLost = true;
        service.close(digest);
        assertThat(fake.entries).hasSize(1);
        for (int i = 0; i < 2; i++) {
            assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.NotFound.class);
        }
    }

    @Test
    @DisplayName("退出与缓存回填并发（查库 → 退出完成 → 写缓存）：此后原令牌立即失效")
    void closedSessionStaysClosedWhenRefilledConcurrently() {
        FakeCache fake = new FakeCache();
        SessionService service = serviceWith(fake);
        String digest = SecureTokens.digest(openBuyerSession().token());

        fake.beforeNextPut = () -> service.close(digest);
        service.resolve(OperatorType.BUYER, digest, true);
        assertThat(sessionService.find(digest)).isEmpty();
        assertThat(fake.entries).hasSize(1);
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.NotFound.class);
    }

    @Test
    @DisplayName("更新活跃时刻发现会话行已删除：此后并发请求写回的新缓存也不采信")
    void rowFoundMissingOnTouchStaysClosed() {
        FakeCache fake = new FakeCache();
        SessionService service = serviceWith(fake);
        String digest = SecureTokens.digest(openBuyerSession().token());
        CLOCK.advance(Duration.ofSeconds(30));
        service.resolve(OperatorType.BUYER, digest, true);
        Map<String, String> beforeTouch = Map.copyOf(fake.entries);
        CLOCK.advance(Duration.ofSeconds(30));
        service.resolve(OperatorType.BUYER, digest, true);
        Map<String, String> afterTouch = Map.copyOf(fake.entries);
        assertThat(afterTouch).isNotEqualTo(beforeTouch);

        mapper.deleteById(sessionService.find(digest).orElseThrow().getId());
        fake.entries.putAll(beforeTouch);
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.NotFound.class);
        fake.entries.putAll(afterTouch);
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.NotFound.class);
    }

    @Test
    @DisplayName("缓存条目自查库起最多用 60 秒，与何时写入 Redis 无关：注销记录不在本实例时，原令牌也不会超过 60 秒")
    void cacheEntryUsableForSixtySecondsFromLoad() {
        FakeCache fake = new FakeCache();
        SessionService service = serviceWith(fake);
        String digest = SecureTokens.digest(openBuyerSession().token());
        service.resolve(OperatorType.BUYER, digest, true);
        mapper.deleteById(sessionService.find(digest).orElseThrow().getId());

        CLOCK.advance(Duration.ofSeconds(59));
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.Active.class);
        CLOCK.advance(Duration.ofSeconds(1));
        assertThat(service.resolve(OperatorType.BUYER, digest, true)).isInstanceOf(SessionLookup.NotFound.class);
    }

    private SessionService serviceWith(KeyValueCache fake) {
        return new SessionService(
                mapper, new SessionCache(fake, new RedisKeys("test")), new ClosedSessions(), jsonMapper, CLOCK);
    }

    /** 可编排「删除丢失」与「写入前发生其他操作」的缓存；不模拟 TTL。 */
    private static final class FakeCache implements KeyValueCache {

        private final Map<String, String> entries = new HashMap<>();
        private boolean isEvictLost;
        private Runnable beforeNextPut = () -> {};

        @Override
        public Optional<String> get(String key) {
            return Optional.ofNullable(entries.get(key));
        }

        @Override
        public void put(String key, String value, Duration ttl) {
            Runnable interleaved = beforeNextPut;
            beforeNextPut = () -> {};
            interleaved.run();
            entries.put(key, value);
        }

        @Override
        public void evict(String key) {
            if (!isEvictLost) {
                entries.remove(key);
            }
        }
    }
}
