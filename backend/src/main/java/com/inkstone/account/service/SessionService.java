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
 */
@Service
public class SessionService implements SessionResolver {

    /** 最后活跃时刻最多每 60 秒落库一次（database.md 4.4）。 */
    private static final Duration TOUCH_INTERVAL = Duration.ofSeconds(60);

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    private final SessionMapper mapper;
    private final SessionCache cache;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public SessionService(SessionMapper mapper, SessionCache cache, JsonMapper jsonMapper, Clock clock) {
        this.mapper = mapper;
        this.cache = cache;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    /**
     * 登录成功后新建会话：每次都生成新令牌，不沿用请求带来的令牌（防会话固定）；账号的其他会话不受影响。
     *
     * @param validity 绝对有效期
     * @throws IllegalArgumentException {@code accountType} 不是可登录的账号类型（{@code SYSTEM}）
     */
    @Transactional(rollbackFor = Exception.class)
    public OpenedSession open(
            OperatorType accountType, long accountId, LoginMethod loginMethod, boolean isRemember, Duration validity) {
        if (!accountType.isAccountType()) {
            throw new IllegalArgumentException("not a login account type: " + accountType);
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
        session.setLastActiveAt(now);
        session.setExpiresAt(now.plus(validity));
        session.setCreatedAt(now);
        session.setUpdatedAt(now);
        mapper.insert(session);
        return new OpenedSession(token, session.getExpiresAt(), validity, isRemember);
    }

    @Override
    public SessionLookup resolve(OperatorType accountType, String tokenDigest) {
        Optional<Session> cached = cache.get(tokenDigest).flatMap(this::parse);
        Session session = cached.or(() -> find(tokenDigest)).orElse(null);
        if (session == null || session.getAccountType() != accountType) {
            return new SessionLookup.NotFound();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (session.isExpired(now)) {
            return new SessionLookup.Expired();
        }
        if (Deadlines.isExpired(session.getLastActiveAt().plus(TOUCH_INTERVAL), now)) {
            if (!touch(session, now)) {
                // 会话行已被退出登录删除，命中的是残留缓存
                cache.evict(tokenDigest);
                return new SessionLookup.NotFound();
            }
            cache.put(tokenDigest, jsonMapper.writeValueAsString(session));
        } else if (cached.isEmpty()) {
            cache.put(tokenDigest, jsonMapper.writeValueAsString(session));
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

    /** 缓存内容无法解析时视为未命中（回源后覆盖）。 */
    private Optional<Session> parse(String json) {
        try {
            return Optional.of(jsonMapper.readValue(json, Session.class));
        } catch (JacksonException e) {
            log.debug("session cache unreadable, reloading from database");
            return Optional.empty();
        }
    }
}
