package com.inkstone.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.support.IntegrationTestBase;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/** 种子集成测试（TL-A09、coding-standards 8.3-8）：空库执行全部迁移与 base + demo 种子，断言行数与关键行。 */
class SeedDataIT extends IntegrationTestBase {

    /** 每张种子表的期望行数（docs/03-design/seed.sql）。 */
    private static final Map<String, Integer> EXPECTED_ROWS = new LinkedHashMap<>();

    static {
        EXPECTED_ROWS.put("sys_param", 8);
        EXPECTED_ROWS.put("sys_region", 38);
        EXPECTED_ROWS.put("acc_ops", 2);
        EXPECTED_ROWS.put("acc_merchant", 2);
        EXPECTED_ROWS.put("shop", 2);
        EXPECTED_ROWS.put("shop_return_address", 3);
        EXPECTED_ROWS.put("sys_file", 24);
        EXPECTED_ROWS.put("prd_product", 10);
        EXPECTED_ROWS.put("prd_media", 24);
        EXPECTED_ROWS.put("prd_spec", 4);
        EXPECTED_ROWS.put("prd_spec_value", 8);
        EXPECTED_ROWS.put("prd_sku", 15);
        EXPECTED_ROWS.put("cul_archive", 10);
        EXPECTED_ROWS.put("cul_archive_version", 10);
        EXPECTED_ROWS.put("cul_archive_pattern", 6);
        EXPECTED_ROWS.put("cul_knowledge_entry", 9);
        EXPECTED_ROWS.put("cul_knowledge_revision", 9);
        EXPECTED_ROWS.put("cul_knowledge_source", 14);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Test
    @DisplayName("TL-A09 classpath 中全部版本迁移与种子脚本都已成功执行，无失败迁移")
    void allMigrationsApplied() throws Exception {
        Set<String> scripts = new TreeSet<>();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (String location : List.of("db/migration", "db/seed/base", "db/seed/demo")) {
            for (Resource resource : resolver.getResources("classpath*:" + location + "/*.sql")) {
                scripts.add(resource.getFilename());
            }
        }
        Set<String> succeeded = new TreeSet<>(
                jdbcTemplate.queryForList("SELECT script FROM flyway_schema_history WHERE success = 1", String.class));
        Integer failed = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 0", Integer.class);

        assertThat(scripts).isNotEmpty();
        assertThat(succeeded).containsAll(scripts);
        assertThat(failed).isZero();
    }

    @Test
    @DisplayName("TL-A09 每张种子表的行数与种子一致")
    void seedTablesHaveExpectedRows() {
        assertThat(countRows()).isEqualTo(EXPECTED_ROWS);
    }

    @Test
    @DisplayName("TL-A09 关键行：G1 在售、¥6,800.00、生效档案 V1（五福捧寿）")
    void keyDemoRowsPresent() {
        Map<String, Object> g1 =
                jdbcTemplate.queryForMap("SELECT p.name, p.status, p.product_type, s.price, s.stock FROM prd_product p"
                        + " JOIN prd_sku s ON s.product_id = p.id WHERE p.id = 101");
        Map<String, Object> archive =
                jdbcTemplate.queryForMap("SELECT v.version_no, v.status, v.pit, v.carving_theme FROM cul_archive a"
                        + " JOIN cul_archive_version v ON v.id = a.effective_version_id WHERE a.product_id = 101");

        assertThat(g1)
                .containsEntry("name", "端溪麻子坑 蝠寿双全随形砚")
                .containsEntry("status", "ON_SALE")
                .containsEntry("product_type", "UNIQUE")
                .containsEntry("stock", 1);
        assertThat((BigDecimal) g1.get("price")).isEqualByComparingTo("6800.00");
        assertThat(archive)
                .containsEntry("version_no", 1)
                .containsEntry("status", "APPROVED")
                .containsEntry("pit", "麻子坑")
                .containsEntry("carving_theme", "五福捧寿");
    }

    @Test
    @DisplayName("database.md 8.1 种子重复执行不报错、不增行、不覆盖运营已修改的数据")
    void seedsAreIdempotentAndKeepModifiedData() throws Exception {
        jdbcTemplate.update("UPDATE sys_param SET param_value = 60 WHERE code = 'P-01'");
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setSqlScriptEncoding("UTF-8");
            populator.addScripts(
                    new PathMatchingResourcePatternResolver().getResources("classpath:db/seed/**/R__*.sql"));
            populator.execute(dataSource);

            assertThat(countRows()).isEqualTo(EXPECTED_ROWS);
            assertThat(jdbcTemplate.queryForObject(
                            "SELECT param_value FROM sys_param WHERE code = 'P-01'", BigDecimal.class))
                    .isEqualByComparingTo("60");
        } finally {
            jdbcTemplate.update("UPDATE sys_param SET param_value = 30 WHERE code = 'P-01'");
        }
    }

    @Test
    @DisplayName("database.md 1.5 CHECK 约束生效：越界参数值与负库存被拒绝")
    void checkConstraintsEnforced() {
        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE sys_param SET param_value = 999 WHERE code = 'P-01'"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_sys_param_range");
        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE prd_sku SET stock = -1 WHERE id = 1101"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_prd_sku_stock");
    }

    private Map<String, Integer> countRows() {
        Map<String, Integer> actual = new LinkedHashMap<>();
        EXPECTED_ROWS
                .keySet()
                .forEach(table ->
                        actual.put(table, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class)));
        return actual;
    }
}
