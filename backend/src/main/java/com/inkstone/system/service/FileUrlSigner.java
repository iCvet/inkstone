package com.inkstone.system.service;

import com.inkstone.common.audit.OperatorType;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 私有文件地址的短期签名（API-394）：{@code sig = base64url(HMAC-SHA256(密钥, file_id|端|账号 ID|exp))}，签发后 2 小时内、只对签名时的端与账号
 * 有效。
 *
 * <p>密钥取 {@code inkstone.storage.url-sign-secret}；未配置时每次启动随机生成，重启前签发的地址随之失效（前端刷新所在页面即可重新获取）。
 * 多实例部署必须配置为同一个值。已配置但不足 {@value #MIN_KEY_BYTES} 字节时启动失败（architecture.md 6.5）。
 */
@Component
class FileUrlSigner {

    static final Duration VALIDITY = Duration.ofHours(2);

    private static final String ALGORITHM = "HmacSHA256";
    private static final int MIN_KEY_BYTES = 32;

    private static final Logger log = LoggerFactory.getLogger(FileUrlSigner.class);

    private final SecretKeySpec key;
    private final Clock clock;

    FileUrlSigner(@Value("${inkstone.storage.url-sign-secret:}") String secret, Clock clock) {
        byte[] keyBytes;
        if (secret.isBlank()) {
            log.info("inkstone.storage.url-sign-secret not configured, using a random key for this process");
            keyBytes = new byte[MIN_KEY_BYTES];
            new SecureRandom().nextBytes(keyBytes);
        } else {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
            if (keyBytes.length < MIN_KEY_BYTES) {
                throw new IllegalStateException(
                        "inkstone.storage.url-sign-secret must be at least " + MIN_KEY_BYTES + " bytes in UTF-8");
            }
        }
        this.key = new SecretKeySpec(keyBytes, ALGORITHM);
        this.clock = clock;
    }

    /** 签名查询串 {@code exp=…&sig=…}，只含 URL 安全字符。 */
    String sign(long fileId, OperatorType client, long accountId) {
        long exp = clock.instant().plus(VALIDITY).getEpochSecond();
        return "exp=" + exp + "&sig=" + signature(fileId, client, accountId, exp);
    }

    /** 缺少参数、已过期或签名不符时为 false；签名按常量时间比较。 */
    boolean verify(long fileId, OperatorType client, long accountId, Long exp, String sig) {
        if (exp == null || sig == null || clock.instant().getEpochSecond() >= exp) {
            return false;
        }
        return MessageDigest.isEqual(
                signature(fileId, client, accountId, exp).getBytes(StandardCharsets.UTF_8),
                sig.getBytes(StandardCharsets.UTF_8));
    }

    private String signature(long fileId, OperatorType client, long accountId, long exp) {
        String payload = fileId + "|" + client.code() + "|" + accountId + "|" + exp;
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
