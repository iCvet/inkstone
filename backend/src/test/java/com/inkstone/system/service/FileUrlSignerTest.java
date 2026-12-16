package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.support.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 私有文件地址的签名（API-394）。 */
class FileUrlSignerTest {

    private static final String SECRET = "unit-test-secret";

    private final MutableClock clock = MutableClock.at("2026-12-16T10:00:00");
    private final FileUrlSigner signer = new FileUrlSigner(SECRET, clock);

    @Test
    @DisplayName("NFR-007 签名在 2 小时内有效，到期即失效")
    void expiresAfterTwoHours() {
        Signed signed = sign(signer);
        assertThat(signed.exp()).isEqualTo(clock.instant().getEpochSecond() + 7200);

        clock.advance(Duration.ofSeconds(7199));
        assertThat(signer.verify(5, OperatorType.BUYER, 7, signed.exp(), signed.sig()))
                .isTrue();
        clock.advance(Duration.ofSeconds(1));
        assertThat(signer.verify(5, OperatorType.BUYER, 7, signed.exp(), signed.sig()))
                .isFalse();
    }

    @Test
    @DisplayName("NFR-007 换文件、换端、换账号、改过期时刻、改签名或缺参数都无效")
    void boundToFileClientAccountAndExpiry() {
        Signed signed = sign(signer);
        long exp = signed.exp();
        String sig = signed.sig();
        assertThat(signer.verify(6, OperatorType.BUYER, 7, exp, sig)).isFalse();
        assertThat(signer.verify(5, OperatorType.MERCHANT, 7, exp, sig)).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 8, exp, sig)).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 7, exp + 1, sig)).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 7, exp, sig + "A")).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 7, exp, "签名")).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 7, null, sig)).isFalse();
        assertThat(signer.verify(5, OperatorType.BUYER, 7, exp, null)).isFalse();
    }

    @Test
    @DisplayName("配置同一密钥的实例互认；未配置时各实例随机生成，互不相认")
    void secretDecidesInteroperability() {
        Signed signed = sign(signer);
        assertThat(new FileUrlSigner(SECRET, clock).verify(5, OperatorType.BUYER, 7, signed.exp(), signed.sig()))
                .isTrue();
        Signed random = sign(new FileUrlSigner("", clock));
        assertThat(new FileUrlSigner("", clock).verify(5, OperatorType.BUYER, 7, random.exp(), random.sig()))
                .isFalse();
    }

    private record Signed(long exp, String sig) {}

    private static Signed sign(FileUrlSigner signer) {
        String query = signer.sign(5, OperatorType.BUYER, 7);
        assertThat(query).matches("exp=\\d+&sig=[A-Za-z0-9_-]{43}");
        return new Signed(
                Long.parseLong(query.substring(4, query.indexOf('&'))), query.substring(query.indexOf("sig=") + 4));
    }
}
