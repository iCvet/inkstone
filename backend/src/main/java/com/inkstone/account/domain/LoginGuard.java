package com.inkstone.account.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.time.Deadlines;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 登录失败锁定（database.md 4.6 {@code acc_login_guard}，P-11）：按「账号类型 + 登录标识」记连续失败次数，未注册的手机号同样记录。
 */
@TableName("acc_login_guard")
public class LoginGuard {

    @TableId(type = IdType.AUTO)
    private Long id;

    private OperatorType accountType;
    private String loginKey;
    private Integer failCount;
    private LocalDateTime lockedUntil;
    private LocalDateTime lastFailedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static LoginGuard create(OperatorType accountType, String loginKey, LocalDateTime now) {
        LoginGuard guard = new LoginGuard();
        guard.accountType = accountType;
        guard.loginKey = loginKey;
        guard.failCount = 0;
        guard.createdAt = now;
        guard.updatedAt = now;
        return guard;
    }

    public boolean isLocked(LocalDateTime now) {
        return lockedUntil != null && !Deadlines.isExpired(lockedUntil, now);
    }

    /** 记 1 次失败：达到上限即锁定；上一次锁定已到期时从 1 重新计。只在未锁定时调用。 */
    public void recordFailure(LocalDateTime now, int maxFailures, Duration lockDuration) {
        if (lockedUntil != null) {
            reset();
        }
        failCount++;
        lastFailedAt = now;
        if (failCount >= maxFailures) {
            lockedUntil = now.plus(lockDuration);
        }
    }

    /** 登录成功：连续失败次数清零。 */
    public void reset() {
        failCount = 0;
        lockedUntil = null;
    }

    /** 距解锁的分钟数，不足 1 分钟按 1 分钟（「请 {minutes} 分钟后再试」）。只在锁定时调用。 */
    public long minutesUntilUnlock(LocalDateTime now) {
        return Duration.between(now, lockedUntil).plusSeconds(59).toMinutes();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OperatorType getAccountType() {
        return accountType;
    }

    public void setAccountType(OperatorType accountType) {
        this.accountType = accountType;
    }

    public String getLoginKey() {
        return loginKey;
    }

    public void setLoginKey(String loginKey) {
        this.loginKey = loginKey;
    }

    public Integer getFailCount() {
        return failCount;
    }

    public void setFailCount(Integer failCount) {
        this.failCount = failCount;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public LocalDateTime getLastFailedAt() {
        return lastFailedAt;
    }

    public void setLastFailedAt(LocalDateTime lastFailedAt) {
        this.lastFailedAt = lastFailedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
