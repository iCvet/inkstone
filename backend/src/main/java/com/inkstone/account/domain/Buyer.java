package com.inkstone.account.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/** 买家账号（database.md 4.1 {@code acc_buyer}）。 */
@TableName("acc_buyer")
public class Buyer {

    private static final String DEFAULT_NICKNAME_PREFIX = "砚友";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String phone;
    private String nickname;
    private String passwordHash;
    private LocalDateTime agreementAcceptedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 验证码登录时自动注册（REQ-001 规则 5、6）：默认昵称「砚友」+ 手机号后 4 位，未设置密码，注册时刻即同意协议的时刻。 */
    public static Buyer register(String phone, LocalDateTime now) {
        Buyer buyer = new Buyer();
        buyer.phone = phone;
        buyer.nickname = DEFAULT_NICKNAME_PREFIX + phone.substring(phone.length() - 4);
        buyer.agreementAcceptedAt = now;
        buyer.createdAt = now;
        buyer.updatedAt = now;
        return buyer;
    }

    public boolean hasPassword() {
        return passwordHash != null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getAgreementAcceptedAt() {
        return agreementAcceptedAt;
    }

    public void setAgreementAcceptedAt(LocalDateTime agreementAcceptedAt) {
        this.agreementAcceptedAt = agreementAcceptedAt;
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
