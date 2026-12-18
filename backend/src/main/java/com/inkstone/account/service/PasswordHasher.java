package com.inkstone.account.service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 登录密码的 BCrypt 加盐哈希（cost 12，architecture.md 6.1、coding-standards 安全清单）。
 *
 * <p>BCrypt 只取前 72 字节：超过 72 字节的密码不可能是已保存的密码，校验直接判不匹配；生成哈希时拒绝（配置错误应尽早暴露）。
 */
@Component
class PasswordHasher {

    static final int COST = 12;

    /** BCrypt 能处理的密码最大字节数（UTF-8）。 */
    static final int MAX_BYTES = 72;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(COST);

    /** 账号不存在或未设置密码时用于比对的哈希，使这类失败与密码错误耗时相近，不能据响应时间判断账号是否存在。 */
    private volatile String dummyHash;

    /**
     * @throws IllegalArgumentException 密码超过 {@value #MAX_BYTES} 字节
     */
    String hash(String password) {
        if (!fitsBcrypt(password)) {
            throw new IllegalArgumentException("password exceeds " + MAX_BYTES + " bytes");
        }
        return encoder.encode(password);
    }

    /**
     * @param passwordHash 已保存的哈希；{@code null}（账号不存在或未设置密码）时照常做一次比对后返回 {@code false}
     */
    boolean matches(String password, String passwordHash) {
        if (!fitsBcrypt(password)) {
            return false;
        }
        if (passwordHash == null) {
            encoder.matches(password, dummyHash());
            return false;
        }
        return encoder.matches(password, passwordHash);
    }

    private String dummyHash() {
        String hash = dummyHash;
        if (hash == null) {
            hash = encoder.encode(UUID.randomUUID().toString());
            dummyHash = hash;
        }
        return hash;
    }

    private static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
