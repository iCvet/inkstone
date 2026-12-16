package com.inkstone.account.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.time.Deadlines;
import java.time.LocalDateTime;

/**
 * 登录会话（database.md 4.4 {@code acc_session}，三端共用）：只存令牌的 SHA-256 摘要；退出即删除行，没有「已注销」状态。
 */
@TableName("acc_session")
public class Session {

    @TableId(type = IdType.AUTO)
    private Long id;

    private OperatorType accountType;
    private Long accountId;
    private String tokenHash;
    private LoginMethod loginMethod;
    private Boolean isRemember;
    private Boolean isDesktop;
    private Integer idleTimeoutMinutes;
    private LocalDateTime lastActiveAt;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 是否已失效：到绝对过期时刻，或超过无操作时长（database.md 4.4「有效判定」）。 */
    public boolean isExpired(LocalDateTime now) {
        return Deadlines.isExpired(expiresAt, now)
                || (idleTimeoutMinutes != null
                        && Deadlines.isExpired(lastActiveAt.plusMinutes(idleTimeoutMinutes), now));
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

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public LoginMethod getLoginMethod() {
        return loginMethod;
    }

    public void setLoginMethod(LoginMethod loginMethod) {
        this.loginMethod = loginMethod;
    }

    public Boolean getIsRemember() {
        return isRemember;
    }

    public void setIsRemember(Boolean isRemember) {
        this.isRemember = isRemember;
    }

    public Boolean getIsDesktop() {
        return isDesktop;
    }

    public void setIsDesktop(Boolean isDesktop) {
        this.isDesktop = isDesktop;
    }

    public Integer getIdleTimeoutMinutes() {
        return idleTimeoutMinutes;
    }

    public void setIdleTimeoutMinutes(Integer idleTimeoutMinutes) {
        this.idleTimeoutMinutes = idleTimeoutMinutes;
    }

    public LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(LocalDateTime lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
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
