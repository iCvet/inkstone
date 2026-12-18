package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.web.ClientIpResolver;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.SeedAccounts;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** 种子账号初始密码（database.md 8.1）：启动例程只写未设置密码的账号；API-397 重置后由第 5 步重写（api/system.md「重置参与方」）。 */
@AutoConfigureMockMvc
@TestPropertySource(
        properties = {
            SeedAccounts.OPS_PASSWORD_PROPERTY,
            SeedAccounts.MERCHANT_PASSWORD_PROPERTY,
            "inkstone.test-support.token=" + SeedPasswordIT.TOKEN
        })
class SeedPasswordIT extends IntegrationTestBase {

    static final String TOKEN = "it-seed-password-token";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SeedPasswordService seedPasswordService;

    private static final String APPLICANT_PHONE = "13800000198";

    /** 数据库为全部集成测试共用：恢复种子账号「未设置密码」的状态（其他用例按需补写）。 */
    @AfterEach
    void cleanUp() {
        jdbc.update("UPDATE acc_ops SET password_hash = NULL WHERE username = 'ops02'");
        jdbc.update("DELETE FROM acc_merchant WHERE phone = ?", APPLICANT_PHONE);
        jdbc.update("DELETE FROM acc_session");
        jdbc.update("DELETE FROM acc_login_guard");
    }

    @Test
    @DisplayName("database.md 8.1 只给种子账号中 password_hash 为空的写入 BCrypt（cost 12）哈希，已有密码不覆盖；入驻注册的商家不写；日志不含密码")
    void writesOnlyMissingPasswords() {
        String existing = encoder.encode("kept-password");
        jdbc.update("UPDATE acc_ops SET password_hash = NULL");
        jdbc.update("UPDATE acc_ops SET password_hash = ? WHERE username = 'ops02'", existing);
        jdbc.update("UPDATE acc_merchant SET password_hash = NULL");
        jdbc.update("INSERT INTO acc_merchant (phone) VALUES (?)", APPLICANT_PHONE);

        Logger logger = (Logger) LoggerFactory.getLogger(SeedPasswordService.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            seedPasswordService.writeMissing();
        } finally {
            logger.detachAppender(logs);
        }

        String admin = hash("SELECT password_hash FROM acc_ops WHERE username = 'admin'");
        assertThat(admin).startsWith("$2a$12$");
        assertThat(encoder.matches(SeedAccounts.OPS_PASSWORD, admin)).isTrue();
        assertThat(hash("SELECT password_hash FROM acc_ops WHERE username = 'ops02'"))
                .isEqualTo(existing);
        List<String> merchants = jdbc.queryForList(
                "SELECT password_hash FROM acc_merchant WHERE phone IN (?, ?) ORDER BY id",
                String.class,
                SeedAccounts.MERCHANT_MOSHIZHAI,
                SeedAccounts.MERCHANT_QINGSHIJU);
        assertThat(merchants).hasSize(2).doesNotHaveDuplicates();
        assertThat(merchants).allMatch(hash -> encoder.matches(SeedAccounts.MERCHANT_PASSWORD, hash));

        assertThat(logs.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .singleElement()
                .asString()
                .contains("ops written=1", "merchants written=2")
                .doesNotContain(SeedAccounts.OPS_PASSWORD, SeedAccounts.MERCHANT_PASSWORD);
        assertThat(hash("SELECT password_hash FROM acc_merchant WHERE phone = '" + APPLICANT_PHONE + "'"))
                .as("非种子商家不写初始密码")
                .isNull();

        seedPasswordService.writeMissing();
        assertThat(hash("SELECT password_hash FROM acc_ops WHERE username = 'admin'"))
                .isEqualTo(admin);
    }

    @Test
    @DisplayName("T-012 DoD 重置参与方：API-397 重置后种子运营 / 商家账号可登录（R-20）")
    void seedAccountsLogInAfterReset() throws Exception {
        mockMvc.perform(post("/api/v1/test-support/reset")
                        .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataset\":\"DEMO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM acc_ops WHERE password_hash IS NULL", Integer.class))
                .isZero();

        mockMvc.perform(post("/api/v1/ops/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("admin"));
        mockMvc.perform(post("/api/v1/merchant/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login_method\":\"PASSWORD\",\"phone\":\"%s\",\"password\":\"%s\"}"
                                .formatted(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shop.shop_name").value("墨石斋"));
    }

    private String hash(String sql) {
        return jdbc.queryForObject(sql, String.class);
    }
}
