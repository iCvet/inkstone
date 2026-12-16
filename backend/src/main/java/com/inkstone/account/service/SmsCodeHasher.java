package com.inkstone.account.service;

import com.inkstone.account.domain.SmsPurpose;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 验证码的 HMAC-SHA256（database.md 4.5）：6 位数字可穷举，普通摘要不足以保护库中的值，因此带密钥；手机号与用途一并计入，验证码不能跨
 * 手机号或用途使用。
 *
 * <p>密钥取 {@code inkstone.sms.code-hash-secret}；未配置时每次启动随机生成，只影响重启前 5 分钟内发出、尚未使用的验证码（须重新获取）。
 * 多实例部署必须配置为同一个值。
 */
@Component
class SmsCodeHasher {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int RANDOM_KEY_BYTES = 32;

    private final SecretKeySpec key;

    SmsCodeHasher(@Value("${inkstone.sms.code-hash-secret:}") String secret) {
        this.key =
                new SecretKeySpec(secret.isBlank() ? randomKey() : secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /** 小写十六进制，64 位。 */
    String hash(String phone, SmsPurpose purpose, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] hash = mac.doFinal((phone + '|' + purpose.code() + '|' + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 常量时间比较。 */
    boolean matches(String expectedHash, String phone, SmsPurpose purpose, String code) {
        return MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.US_ASCII),
                hash(phone, purpose, code).getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] randomKey() {
        byte[] bytes = new byte[RANDOM_KEY_BYTES];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }
}
