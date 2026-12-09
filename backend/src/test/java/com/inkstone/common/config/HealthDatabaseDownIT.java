package com.inkstone.common.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.support.IntegrationTestBase;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 数据库不可用时的健康端点（CR-T-007 问题 1，architecture.md 6.3 第 4 条）：关闭本上下文的连接池模拟数据库不可用，健康端点仍是统一的
 * 健康 JSON——{@code db} DOWN、整体 503，{@code outbox} 积压查询失败显示 DEGRADED 并带 {@code error}，而不是 500 / 50000。
 * 连接池关闭后本上下文不可再用，测试后丢弃。
 */
@AutoConfigureMockMvc
@DirtiesContext
class HealthDatabaseDownIT extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Test
    @DisplayName("CR-T-007 问题 1 数据库不可用：/actuator/health 为 503 + db DOWN，outbox DEGRADED 带 error，不是 500")
    void healthIs503WithDbDownWhenDatabaseUnavailable() throws Exception {
        ((HikariDataSource) dataSource).close();

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.components.db.status").value("DOWN"))
                .andExpect(jsonPath("$.components.outbox.status").value("DEGRADED"))
                .andExpect(jsonPath("$.components.outbox.details.error", containsString("Exception")))
                .andExpect(jsonPath("$.components.outbox.details.pending_count").doesNotExist());
    }
}
