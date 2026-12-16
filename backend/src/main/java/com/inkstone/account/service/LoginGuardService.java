package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.LoginGuard;
import com.inkstone.account.mapper.LoginGuardMapper;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.mask.Masks;
import com.inkstone.common.time.BeijingTime;
import com.inkstone.system.service.TechParamService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 登录失败锁定（P-11、database.md 4.6，各端各种登录方式共用）：同一「账号类型 + 登录标识」的登录尝试由 {@code acc_login_guard} 的行锁
 * 串行化，失败计数不丢失，锁定期内不会有并发的尝试通过，自动注册也不会并发。
 */
@Service
public class LoginGuardService {

    private static final Logger log = LoggerFactory.getLogger(LoginGuardService.class);

    private final LoginGuardMapper mapper;
    private final TransactionTemplate transaction;
    private final TechParamService techParams;
    private final Clock clock;

    public LoginGuardService(
            LoginGuardMapper mapper, TransactionTemplate transaction, TechParamService techParams, Clock clock) {
        this.mapper = mapper;
        this.transaction = transaction;
        this.techParams = techParams;
        this.clock = clock;
    }

    /**
     * 执行一次登录尝试；不得在已有事务中调用（失败计数要在抛出拒绝之前提交）。
     *
     * @param attempt 校验凭证，正确时完成登录的全部写入；与锁定检查、失败计数 / 清零在同一事务内执行。其中抛出的 {@link BizException}
     *     （如未同意协议）使事务回滚，不计失败
     * @throws IllegalStateException 在已有事务中调用
     * @throws BizException 10006 处于锁定期，或本次失败达到上限；否则为 {@link CredentialCheck.Failed} 给出的错误码
     */
    public <T> T attempt(OperatorType accountType, String loginKey, Supplier<CredentialCheck<T>> attempt) {
        if (!accountType.isAccountType()) {
            throw new IllegalArgumentException("not a login account type: " + accountType);
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("login attempt must not run inside an existing transaction");
        }
        ensureRow(accountType, loginKey);
        Outcome<T> outcome = transaction.execute(status -> {
            LoginGuard guard = mapper.selectOne(condition(accountType, loginKey).last("FOR UPDATE"));
            LocalDateTime now = LocalDateTime.now(clock);
            if (guard.isLocked(now)) {
                return new Outcome<>(null, locked(guard, now));
            }
            return switch (attempt.get()) {
                case CredentialCheck.Passed<T>(T value) -> {
                    guard.reset();
                    save(guard, now);
                    yield new Outcome<>(value, null);
                }
                case CredentialCheck.Failed<T>(ErrorCode errorCode) -> {
                    guard.recordFailure(now, techParams.loginMaxFailures(), techParams.loginLockDuration());
                    save(guard, now);
                    yield new Outcome<>(null, rejected(guard, errorCode, now));
                }
            };
        });
        if (outcome.rejection() != null) {
            throw outcome.rejection();
        }
        return outcome.value();
    }

    /**
     * 保证行存在，在锁行的事务之前单独提交：若在同一事务里对不存在的行 {@code FOR UPDATE} 再插入，并发的首次登录会因间隙锁互相等待而死锁。
     */
    private void ensureRow(OperatorType accountType, String loginKey) {
        if (mapper.exists(condition(accountType, loginKey))) {
            return;
        }
        try {
            mapper.insert(LoginGuard.create(accountType, loginKey, LocalDateTime.now(clock)));
        } catch (DuplicateKeyException e) {
            log.debug("login guard row created concurrently");
        }
    }

    private void save(LoginGuard guard, LocalDateTime now) {
        mapper.update(new LambdaUpdateWrapper<LoginGuard>()
                .set(LoginGuard::getFailCount, guard.getFailCount())
                .set(LoginGuard::getLockedUntil, guard.getLockedUntil())
                .set(LoginGuard::getLastFailedAt, guard.getLastFailedAt())
                .set(LoginGuard::getUpdatedAt, now)
                .eq(LoginGuard::getId, guard.getId()));
    }

    private static BizException rejected(LoginGuard guard, ErrorCode errorCode, LocalDateTime now) {
        if (!guard.isLocked(now)) {
            return BizException.of(errorCode);
        }
        log.info(
                "login locked: accountType={}, loginKey={}, lockedUntil={}",
                guard.getAccountType(),
                Masks.phone(guard.getLoginKey()),
                guard.getLockedUntil());
        return locked(guard, now);
    }

    private static BizException locked(LoginGuard guard, LocalDateTime now) {
        return BizException.of(ErrorCode.ACCOUNT_LOGIN_LOCKED)
                .with(
                        "locked_until",
                        guard.getLockedUntil().atZone(BeijingTime.ZONE).toOffsetDateTime())
                .with("minutes", guard.minutesUntilUnlock(now));
    }

    private static LambdaQueryWrapper<LoginGuard> condition(OperatorType accountType, String loginKey) {
        return new LambdaQueryWrapper<LoginGuard>()
                .eq(LoginGuard::getAccountType, accountType)
                .eq(LoginGuard::getLoginKey, loginKey);
    }

    /** 事务的结果：拒绝要在提交之后才抛出。 */
    private record Outcome<T>(T value, BizException rejection) {}
}
