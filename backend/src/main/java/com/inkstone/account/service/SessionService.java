package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.Session;
import com.inkstone.account.mapper.SessionMapper;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.redis.SessionCache;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.common.security.SessionLookup;
import com.inkstone.common.security.SessionResolver;
import com.inkstone.common.time.Deadlines;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 登录会话（architecture.md 6.1、ADR-006，三端共用）：{@code acc_session} 为准，会话行经 {@link SessionCache} 缓存 ≤ 60 秒，Redis
 * 不可用时直接查库。
 *
 * <p>会话失效以删除会话行为准，本实例内立即生效，不依赖缓存删除成功（{@link ClosedSessions}）。多实例部署时，若缓存删除失败，其他实例仍可能在查库后
 * 60 秒内认可该会话。
 */
@Service
public class SessionService implements SessionResolver {

    /** 最后活跃时刻最多每 60 秒落库一次（database.md 4.4）。 */
    private static final Duration TOUCH_INTERVAL = Duration.ofSeconds(60);

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    private final SessionMapper mapper;
    private final SessionCache cache;
    private final ClosedSessions closedSessions;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    SessionService(
            SessionMapper mapper,
            SessionCache cache,
            ClosedSessions closedSessions,
            JsonMapper jsonMapper,
            Clock clock) {
        this.mapper = mapper;
        this.cache = cache;
        this.closedSessions = closedSessions;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    /**
     * 登录成功后新建会话：每次都生成新令牌，不沿用请求带来的令牌（防会话固定）；账号的其他会话不受影响。
     *
     * @param validity 绝对有效期
     * @param idleTimeout 无操作超时（整分钟，database.md 4.4 {@code idle_timeout_minutes}）：后台为 2 小时；{@code null} 表示不按空闲失效
     *     （买家）
     * @throws IllegalArgumentException {@code accountType} 不是可登录的账号类型（{@code SYSTEM}），或 {@code idleTimeout} 不是正的整分钟
     */
    @Transactional(rollbackFor = Exception.class)
    public OpenedSession open(
            OperatorType accountType,
            long accountId,
            LoginMethod loginMethod,
            boolean isRemember,
            Duration validity,
            Duration idleTimeout) {
        if (!accountType.isAccountType()) {
            throw new IllegalArgumentException("not a login account type: " + accountType);
        }
        if (idleTimeout != null
                && (idleTimeout.toMinutes() < 1 || !idleTimeout.equals(Duration.ofMinutes(idleTimeout.toMinutes())))) {
            throw new IllegalArgumentException("idle timeout must be a positive number of minutes: " + idleTimeout);
        }
        String token = SecureTokens.generate();
        LocalDateTime now = LocalDateTime.now(clock);
        Session session = new Session();
        session.setAccountType(accountType);
        session.setAccountId(accountId);
        session.setTokenHash(SecureTokens.digest(token));
        session.setLoginMethod(loginMethod);
        session.setIsRemember(isRemember);
        session.setIsDesktop(false);
        session.setIdleTimeoutMinutes(idleTimeout == null ? null : Math.toIntExact(idleTimeout.toMinutes()));
        session.setLastActiveAt(now);
        session.setExpiresAt(now.plus(validity));
        session.setCreatedAt(now);
        session.setUpdatedAt(now);
        mapper.insert(session);
        return new OpenedSession(token, session.getExpiresAt(), validity, isRemember);
    }

    @Override
    public SessionLookup resolve(OperatorType accountType, String tokenDigest, boolean refreshActivity) {
        // 在查库之前取时刻：缓存条目的可用期从此刻算起，写入 Redis 再晚也不延长
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<Session> cached = readCache(tokenDigest, now);
        Session session = cached.or(() -> find(tokenDigest)).orElse(null);
        if (session == null || session.getAccountType() != accountType) {
            return new SessionLookup.NotFound();
        }
        if (session.isExpired(now)) {
            return new SessionLookup.Expired();
        }
        if (refreshActivity && Deadlines.isExpired(session.getLastActiveAt().plus(TOUCH_INTERVAL), now)) {
            if (!touch(session, now)) {
                // 会话行已被退出登录删除，命中的是残留缓存
                forget(tokenDigest);
                return new SessionLookup.NotFound();
            }
            writeCache(tokenDigest, session, now);
        } else if (cached.isEmpty()) {
            writeCache(tokenDigest, session, now);
        }
        return new SessionLookup.Active(new CurrentUser(accountType, session.getAccountId(), tokenDigest));
    }

    /** 按令牌摘要查会话行（数据库当前值，不判断是否过期）。 */
    public Optional<Session> find(String tokenDigest) {
        return Optional.ofNullable(
                mapper.selectOne(new LambdaQueryWrapper<Session>().eq(Session::getTokenHash, tokenDigest)));
    }

    /** 退出：先删库再删缓存；没有对应会话时不做任何事。 */
    public void close(String tokenDigest) {
        mapper.delete(new LambdaQueryWrapper<Session>().eq(Session::getTokenHash, tokenDigest));
        forget(tokenDigest);
    }

    /** 会话行已删除后调用：先登记再删缓存，缓存删除失败也不影响失效。 */
    private void forget(String tokenDigest) {
        closedSessions.add(tokenDigest);
        cache.evict(tokenDigest);
    }

    /** 更新最后活跃时刻；会话行已不存在时返回 {@code false}。 */
    private boolean touch(Session session, LocalDateTime now) {
        session.setLastActiveAt(now);
        return mapper.update(new LambdaUpdateWrapper<Session>()
                        .set(Session::getLastActiveAt, now)
                        .set(Session::getUpdatedAt, now)
                        .eq(Session::getId, session.getId()))
                == 1;
    }

    /** 已注销、超过可用期或无法解析的缓存都视为未命中（回源后覆盖）。 */
    private Optional<Session> readCache(String tokenDigest, LocalDateTime now) {
        if (!closedSessions.isCacheTrusted(tokenDigest)) {
            return Optional.empty();
        }
        return cache.get(tokenDigest)
                .flatMap(this::parse)
                .filter(entry -> entry.isUsable(now))
                .map(CacheEntry::session);
    }

    private void writeCache(String tokenDigest, Session session, LocalDateTime loadedAt) {
        cache.put(tokenDigest, jsonMapper.writeValueAsString(new CacheEntry(session, loadedAt)));
    }

    private Optional<CacheEntry> parse(String json) {
        try {
            return Optional.of(jsonMapper.readValue(json, CacheEntry.class));
        } catch (JacksonException e) {
            log.debug("session cache unreadable, reloading from database");
            return Optional.empty();
        }
    }

    /**
     * 缓存内容。只靠 Redis 的 TTL 不够：Redis 停顿期间发出的写入可能在恢复后才执行，TTL 从那时才起算。
     *
     * @param loadedAt 确认会话行存在之前的时刻
     */
    record CacheEntry(Session session, LocalDateTime loadedAt) {

        boolean isUsable(LocalDateTime now) {
            return session != null
                    && loadedAt != null
                    && !now.isBefore(loadedAt)
                    && !Deadlines.isExpired(loadedAt.plus(SessionCache.TTL), now);
        }
    }
}
