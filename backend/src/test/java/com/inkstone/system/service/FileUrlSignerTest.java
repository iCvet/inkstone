package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.support.MutableClock;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** 私有文件地址的签名（API-394）。 */
class FileUrlSignerTest {

    private static final String SECRET = "unit-test-secret-of-32-bytes-ok!";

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

    @Test
    @DisplayName("密钥已配置但不足 32 字节（按 UTF-8 计）时启动失败，错误信息不含密钥；恰好 32 字节可用")
    void rejectsShortSecret() {
        String secret = "0123456789abcdef0123456789abcde";
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withBean(Clock.class, () -> clock)
                .withUserConfiguration(FileUrlSigner.class);
        runner.withPropertyValues("inkstone.storage.url-sign-secret=" + secret).run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasStackTraceContaining("inkstone.storage.url-sign-secret must be at least 32 bytes");
            StringWriter trace = new StringWriter();
            context.getStartupFailure().printStackTrace(new PrintWriter(trace));
            assertThat(trace.toString()).doesNotContain(secret);
        });
        runner.withPropertyValues("inkstone.storage.url-sign-secret=" + secret + "f")
                .run(context -> assertThat(context).hasNotFailed());
        // 11 个汉字为 33 字节
        assertThat(new FileUrlSigner("密".repeat(11), clock)).isNotNull();
        assertThatIllegalStateException().isThrownBy(() -> new FileUrlSigner("密".repeat(10), clock));
    }

    private record Signed(long exp, String sig) {}

    private static Signed sign(FileUrlSigner signer) {
        String query = signer.sign(5, OperatorType.BUYER, 7);
        assertThat(query).matches("exp=\\d+&sig=[A-Za-z0-9_-]{43}");
        return new Signed(
                Long.parseLong(query.substring(4, query.indexOf('&'))), query.substring(query.indexOf("sig=") + 4));
    }
}
