package com.inkstone.product.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.account.service.SeedPasswordService;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.port.ProductLifecycleListener;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import com.inkstone.support.Poll;
import com.inkstone.support.SeedAccounts;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** 商家孤品发布与管理 API-070～077（REQ-008 AC1～AC6，api/product.md G03）。 */
@AutoConfigureMockMvc
@TestPropertySource(properties = {SeedAccounts.OPS_PASSWORD_PROPERTY, SeedAccounts.MERCHANT_PASSWORD_PROPERTY})
class MerchantProductIT extends IntegrationTestBase {

    /** 晚于种子数据的写入时刻：本测试的商品按更新时间倒序排在最前。 */
    private static final String START = "2029-06-01T10:00:00";

    private static final String PRODUCTS = "/api/v1/merchant/products";
    private static final String LOGIN = "/api/v1/merchant/auth/login";
    private static final String FILE_KEY_PREFIX = "public/it-product/";
    private static final String APPLICANT_PHONE = "13800000198";
    private static final String APPLICANT_PASSWORD = "it-applicant-Pass#1";
    private static final long MERCHANT_MOSHIZHAI_ID = 1;
    private static final long MERCHANT_QINGSHIJU_ID = 2;
    /** 种子：青石居的孤品「乌金石 · 云龙随形茶盘」。 */
    private static final long OTHER_SHOP_PRODUCT = 203;

    private static final MutableClock CLOCK = MutableClock.at(START);

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private SeedPasswordService seedPasswordService;

    @Autowired
    private RecordingLifecycleListener lifecycle;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private long productIdFloor;
    private Cookie session;

    @BeforeEach
    void setUp() throws Exception {
        CLOCK.setTo(START);
        seedPasswordService.writeMissing();
        productIdFloor = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM prd_product", Long.class);
        lifecycle.events.clear();
        session = login(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD);
    }

    /** 数据库为全部集成测试共用：删除本测试建的商品与文件，恢复店铺状态。 */
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM prd_sku WHERE product_id > ?", productIdFloor);
        jdbc.update("DELETE FROM prd_media WHERE product_id > ?", productIdFloor);
        jdbc.update("DELETE FROM prd_product WHERE id > ?", productIdFloor);
        jdbc.update("DELETE FROM sys_operation_log WHERE target_type = 'PRODUCT' AND target_id > ?", productIdFloor);
        jdbc.update("DELETE FROM sys_file WHERE storage_key LIKE ?", FILE_KEY_PREFIX + "%");
        jdbc.update("UPDATE shop SET status = 'OPEN', frozen_reason = NULL, frozen_at = NULL WHERE id = 1");
        jdbc.update("DELETE FROM acc_merchant WHERE phone = ?", APPLICANT_PHONE);
    }

    // ---- 发布与上架 ----

    @Test
    @DisplayName("REQ-008-AC1 / AC6 新建草稿（5 张图、承诺、价格）→ 上架为在售，库存固定 1、七天无理由「不支持」，列表最前")
    void publishUniqueProduct() throws Exception {
        List<Long> images = files("PRODUCT_IMAGE", 5);
        long descriptionImage = file("DESCRIPTION_IMAGE", MERCHANT_MOSHIZHAI_ID);
        Map<String, Object> body = createBody(images);
        body.put("description", List.of(textBlock("  端溪麻子坑石，石质细腻。 "), imageBlock(descriptionImage)));

        String created = perform(json(post(PRODUCTS), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.product_type").value("UNIQUE"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.status_label").value("草稿"))
                .andExpect(jsonPath("$.data.name").value("端溪麻子坑 蝠寿双全随形砚"))
                .andExpect(jsonPath("$.data.image_file_ids.length()").value(5))
                .andExpect(jsonPath("$.data.image_file_ids[0]").value(images.getFirst()))
                .andExpect(jsonPath("$.data.images.length()").value(5))
                .andExpect(jsonPath("$.data.images[0].file_id").value(images.getFirst()))
                .andExpect(jsonPath("$.data.video").isEmpty())
                .andExpect(jsonPath("$.data.attributes.stone_type").value("DUAN"))
                .andExpect(jsonPath("$.data.attributes.length_mm").value(210))
                .andExpect(jsonPath("$.data.attributes.material_name").isEmpty())
                .andExpect(jsonPath("$.data.description[0].type").value("TEXT"))
                .andExpect(jsonPath("$.data.description[0].text").value("端溪麻子坑石，石质细腻。"))
                .andExpect(jsonPath("$.data.description[0].file_id").doesNotExist())
                .andExpect(jsonPath("$.data.description[1].type").value("IMAGE"))
                .andExpect(jsonPath("$.data.description[1].file_id").value(descriptionImage))
                .andExpect(jsonPath("$.data.description[1].image.file_id").value(descriptionImage))
                .andExpect(jsonPath("$.data.description[1].text").doesNotExist())
                .andExpect(jsonPath("$.data.is_photo_pledged").value(true))
                .andExpect(jsonPath("$.data.price").value("6800.00"))
                .andExpect(jsonPath("$.data.specs").isEmpty())
                .andExpect(jsonPath("$.data.skus.length()").value(1))
                .andExpect(jsonPath("$.data.skus[0].stock").value(1))
                .andExpect(jsonPath("$.data.skus[0].price").value("6800.00"))
                .andExpect(jsonPath("$.data.skus[0].spec_values").isEmpty())
                .andExpect(jsonPath("$.data.skus[0].is_referenced").value(false))
                .andExpect(jsonPath("$.data.seven_day_return.is_supported").value(false))
                .andExpect(jsonPath("$.data.seven_day_return.label").value("不支持"))
                .andExpect(jsonPath("$.data.stock_fixed_note").value("孤品库存固定为 1"))
                .andExpect(jsonPath("$.data.editable_scope").value("ALL"))
                .andExpect(jsonPath("$.data.top_notice").isEmpty())
                .andExpect(jsonPath("$.data.is_ever_ordered").value(false))
                .andExpect(jsonPath("$.data.actions.can_list").value(true))
                .andExpect(jsonPath("$.data.actions.can_delete").value(true))
                .andExpect(jsonPath("$.data.listed_at").isEmpty())
                .andExpect(jsonPath("$.data.updated_at").value("2029-06-01T10:00:00+08:00"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long productId = ((Number) JsonPath.read(created, "$.data.product_id")).longValue();
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM sys_file WHERE storage_key LIKE ? AND referenced_at IS NOT NULL",
                        Integer.class,
                        FILE_KEY_PREFIX + "%"))
                .as("引用的 6 个文件都已标记")
                .isEqualTo(6);
        assertThat(jsonMapper.readTree(jdbc.queryForObject(
                        "SELECT description FROM prd_product WHERE id = ?", String.class, productId)))
                .as("描述列与接口同形（snake_case、空字段不写出）")
                .isEqualTo(jsonMapper.readTree("[{\"type\":\"TEXT\",\"text\":\"端溪麻子坑石，石质细腻。\"},"
                        + "{\"type\":\"IMAGE\",\"file_id\":" + descriptionImage + "}]"));

        CLOCK.advance(Duration.ofMinutes(1));
        perform(post(PRODUCTS + "/" + productId + "/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.product_id").value(productId))
                .andExpect(jsonPath("$.data.status").value("ON_SALE"))
                .andExpect(jsonPath("$.data.listed_at").value("2029-06-01T10:01:00+08:00"));
        assertThat(jdbc.queryForMap("SELECT status, listed_at FROM prd_product WHERE id = ?", productId))
                .containsEntry("status", "ON_SALE");
        assertThat(jdbc.queryForObject("SELECT stock FROM prd_sku WHERE product_id = ?", Integer.class, productId))
                .isEqualTo(1);
        assertThat(lifecycle.events).containsExactly(productId + ":DRAFT->ON_SALE");
        assertThat(logsOf(productId))
                .containsExactly(
                        "PRODUCT_CREATE - {\"status\": \"DRAFT\"}",
                        "PRODUCT_LIST {\"status\": \"DRAFT\"} {\"status\": \"ON_SALE\"}");
        assertThat(jdbc.queryForMap(
                        "SELECT operator_type, operator_id, operator_name FROM sys_operation_log"
                                + " WHERE target_type = 'PRODUCT' AND target_id = ? ORDER BY id LIMIT 1",
                        productId))
                .as("操作人为商家，展示名为店铺名")
                .containsEntry("operator_type", "MERCHANT")
                .containsEntry("operator_id", MERCHANT_MOSHIZHAI_ID)
                .containsEntry(
                        "operator_name", jdbc.queryForObject("SELECT name FROM shop WHERE id = 1", String.class));

        perform(get(PRODUCTS + "/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ON_SALE"))
                .andExpect(jsonPath("$.data.top_notice").value("改价保存后立即生效；已提交的订单仍按下单时的价格"))
                .andExpect(jsonPath("$.data.actions.can_delist").value(true))
                .andExpect(jsonPath("$.data.actions.can_delete").value(false))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delete").value("在售商品不能删除，需先下架"))
                .andExpect(jsonPath("$.data.listed_at").value("2029-06-01T10:01:00+08:00"));
        perform(get(PRODUCTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].product_id").value(productId))
                .andExpect(jsonPath("$.data.items[0].main_image.file_id").value(images.getFirst()))
                .andExpect(
                        jsonPath("$.data.items[0].main_image.thumb_small_url").isString())
                .andExpect(jsonPath("$.data.items[0].price").value("6800.00"))
                .andExpect(jsonPath("$.data.items[0].is_price_from").value(false))
                .andExpect(jsonPath("$.data.items[0].stock_summary.total").value(1))
                .andExpect(jsonPath("$.data.items[0].stock_summary.sku_count").value(1))
                .andExpect(jsonPath("$.data.items[0].stock_summary.is_fixed").value(true))
                .andExpect(jsonPath("$.data.items[0].status_label").value("在售"))
                .andExpect(jsonPath("$.data.items[0].is_sold_out").value(false))
                .andExpect(jsonPath("$.data.items[0].relist_hint").isEmpty())
                .andExpect(jsonPath("$.data.items[0].updated_at").value("2029-06-01T10:01:00+08:00"))
                .andExpect(jsonPath("$.data.shop_status").value("OPEN"));
    }

    @Test
    @DisplayName("REQ-008-AC2 只有 2 张实物图时上架 → 12001「孤品需上传至少 3 张实物图」，商品保持草稿")
    void listingWithTwoImagesFails() throws Exception {
        long productId = create(createBody(files("PRODUCT_IMAGE", 2)));

        perform(post(PRODUCTS + "/" + productId + "/list"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(12001))
                .andExpect(jsonPath("$.data.problems.length()").value(1))
                .andExpect(jsonPath("$.data.problems[0].field").value("image_file_ids"))
                .andExpect(jsonPath("$.data.problems[0].code").value("MIN_COUNT"))
                .andExpect(jsonPath("$.data.problems[0].message").value("孤品需上传至少 3 张实物图"));
        assertThat(statusOf(productId)).isEqualTo("DRAFT");
        assertThat(lifecycle.events).isEmpty();
        assertThat(logsOf(productId)).as("失败的上架不写日志").containsExactly("PRODUCT_CREATE - {\"status\": \"DRAFT\"}");
    }

    @Test
    @DisplayName("保存草稿不校验必填；上架时一次列出全部缺失项")
    void listingReportsAllMissingFields() throws Exception {
        long productId = create(Map.of("product_type", "UNIQUE"));

        perform(get(PRODUCTS + "/" + productId))
                .andExpect(jsonPath("$.data.skus").isEmpty())
                .andExpect(jsonPath("$.data.price").isEmpty());
        String body = perform(post(PRODUCTS + "/" + productId + "/list"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(12001))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<String> fields = JsonPath.read(body, "$.data.problems[*].field");
        assertThat(fields)
                .containsExactly(
                        "category", "name", "image_file_ids", "attributes.length_mm", "is_photo_pledged", "price");
        assertThat(statusOf(productId)).isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("草稿填价格保存时建 SKU（库存 1），清空价格后删除；在售商品不能清空价格")
    void draftPriceCreatesAndRemovesSku() throws Exception {
        long productId = create(Map.of("product_type", "UNIQUE", "name", "端石小砚"));
        assertThat(skuCount(productId)).isZero();

        Map<String, Object> body = saveBody(files("PRODUCT_IMAGE", 3));
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skus[0].stock").value(1))
                .andExpect(jsonPath("$.data.price").value("6800.00"));
        assertThat(skuCount(productId)).isEqualTo(1);

        body.put("price", null);
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skus").isEmpty());
        assertThat(skuCount(productId)).isZero();
        assertThat(logsOf(productId)).as("草稿改价不写日志").containsExactly("PRODUCT_CREATE - {\"status\": \"DRAFT\"}");
    }

    // ---- 状态与可用操作（1 节状态表）----

    @Test
    @DisplayName("REQ-008-AC3 已锁定：不能改价（12002）、下架（12003）、删除（12002），只能改描述；详情提示「商品已被拍下，无法修改」")
    void lockedProductOnlyAllowsDescription() throws Exception {
        long productId = insertProduct("LOCKED", true);

        Map<String, Object> body = saveBody(files("PRODUCT_IMAGE", 3));
        body.put("price", "6600.00");
        expectCode(json(put(PRODUCTS + "/" + productId), body), 12002);
        expectCode(post(PRODUCTS + "/" + productId + "/delist"), 12003);
        expectCode(delete(PRODUCTS + "/" + productId), 12002);
        perform(post(PRODUCTS + "/" + productId + "/list"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(12409))
                .andExpect(jsonPath("$.data.current_status").value("LOCKED"));
        assertThat(priceOf(productId)).isEqualByComparingTo("1000.00");
        assertThat(statusOf(productId)).isEqualTo("LOCKED");

        perform(json(
                        put(PRODUCTS + "/" + productId + "/description"),
                        Map.of("description", List.of(textBlock("补充说明")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.description[0].text").value("补充说明"));
        perform(get(PRODUCTS + "/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.editable_scope").value("DESCRIPTION_ONLY"))
                .andExpect(jsonPath("$.data.price").value("1000.00"))
                .andExpect(jsonPath("$.data.top_notice").value(startsWith("商品已被拍下，无法修改")))
                .andExpect(jsonPath("$.data.actions.can_edit").value(true))
                .andExpect(jsonPath("$.data.actions.is_description_only").value(true))
                .andExpect(jsonPath("$.data.actions.can_delist").value(false))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delist").value("商品已被拍下，无法修改"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.list").doesNotExist())
                .andExpect(jsonPath("$.data.actions.disabled_reasons.edit").doesNotExist());
        assertThat(lifecycle.events).isEmpty();
        assertThat(logsOf(productId)).as("被拒绝的请求与仅改描述都不写日志").isEmpty();
    }

    @Test
    @DisplayName("REQ-008-AC4 在售改价：保存后立即生效（同一 SKU 改价）；在售保存缺必填 → 12001，商品不变")
    void onSalePriceChange() throws Exception {
        long productId = insertProduct("ON_SALE", false);
        long skuId = jdbc.queryForObject("SELECT id FROM prd_sku WHERE product_id = ?", Long.class, productId);
        List<Long> images = files("PRODUCT_IMAGE", 3);
        Map<String, Object> body = saveBody(images);
        body.put("price", "6600.00");

        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ON_SALE"))
                .andExpect(jsonPath("$.data.price").value("6600.00"))
                .andExpect(jsonPath("$.data.skus[0].sku_id").value(skuId));
        assertThat(jdbc.queryForMap("SELECT id, price, stock FROM prd_sku WHERE product_id = ?", productId))
                .containsEntry("id", skuId)
                .containsEntry("price", new BigDecimal("6600.00"))
                .containsEntry("stock", 1);
        assertThat(logsOf(productId))
                .containsExactly("PRODUCT_PRICE_UPDATE {\"price\": \"1000.00\"} {\"price\": \"6600.00\"}");
        body.put("name", "端溪麻子坑 蝠寿双全随形砚（改名）");
        perform(json(put(PRODUCTS + "/" + productId), body)).andExpect(status().isOk());
        assertThat(logsOf(productId)).as("价格未变化（只改了其他字段）不写日志").hasSize(1);

        body.put("image_file_ids", images.subList(0, 2));
        body.put("price", "6500.00");
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(12001))
                .andExpect(jsonPath("$.data.problems[0].field").value("image_file_ids"));
        assertThat(priceOf(productId)).isEqualByComparingTo("6600.00");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM prd_media WHERE product_id = ?", Integer.class, productId))
                .isEqualTo(3);
        assertThat(logsOf(productId)).as("失败的改价不写日志").hasSize(1);
    }

    @Test
    @DisplayName("REQ-008-AC5 曾产生订单的已下架商品不能删除（12006，列表给出原因与重新上架提示）；从未产生订单的可以删除，删除后不可见")
    void deleteRules() throws Exception {
        long ordered = insertProduct("OFF_SHELF", true);
        long neverOrdered = insertProduct("OFF_SHELF", false);
        long draft = insertProduct("DRAFT", false);

        perform(get(PRODUCTS).param("status", "OFF_SHELF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.product_id == %d)].actions.can_delete", ordered)
                        .value(hasItem(false)))
                .andExpect(jsonPath("$.data.items[?(@.product_id == %d)].actions.disabled_reasons.delete", ordered)
                        .value(hasItem("已产生订单的商品不能删除")))
                .andExpect(jsonPath("$.data.items[?(@.product_id == %d)].relist_hint", ordered)
                        .value(hasItem("请确认实物在手后再重新上架")))
                .andExpect(jsonPath("$.data.items[?(@.product_id == %d)].actions.can_list", ordered)
                        .value(hasItem(true)));
        expectCode(delete(PRODUCTS + "/" + ordered), 12006);
        assertThat(statusOf(ordered)).isEqualTo("OFF_SHELF");

        for (long productId : List.of(neverOrdered, draft)) {
            perform(delete(PRODUCTS + "/" + productId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.product_id").value(productId))
                    .andExpect(jsonPath("$.data.status").value("DELETED"));
            assertThat(statusOf(productId)).isEqualTo("DELETED");
            expectCode(delete(PRODUCTS + "/" + productId), 12404);
            expectCode(get(PRODUCTS + "/" + productId), 12404);
        }
        assertThat(lifecycle.events).containsExactly(neverOrdered + ":OFF_SHELF->DELETED", draft + ":DRAFT->DELETED");
        assertThat(logsOf(neverOrdered))
                .containsExactly("PRODUCT_DELETE {\"status\": \"OFF_SHELF\"} {\"status\": \"DELETED\"}");
        assertThat(logsOf(draft)).containsExactly("PRODUCT_DELETE {\"status\": \"DRAFT\"} {\"status\": \"DELETED\"}");
        assertThat(logsOf(ordered)).as("被拒绝的删除不写日志").isEmpty();
        perform(get(PRODUCTS).param("page_size", "50"))
                .andExpect(jsonPath("$.data.items[*].product_id").value(not(hasItem((int) neverOrdered))))
                .andExpect(jsonPath("$.data.items[*].product_id").value(not(hasItem((int) draft))));
    }

    @Test
    @DisplayName("已售出：编辑、上架、下架、删除都返回 12004，只能改描述")
    void soldProductOnlyAllowsDescription() throws Exception {
        long productId = insertProduct("SOLD", true);

        expectCode(json(put(PRODUCTS + "/" + productId), saveBody(files("PRODUCT_IMAGE", 3))), 12004);
        expectCode(post(PRODUCTS + "/" + productId + "/list"), 12004);
        expectCode(post(PRODUCTS + "/" + productId + "/delist"), 12004);
        expectCode(delete(PRODUCTS + "/" + productId), 12004);
        perform(json(put(PRODUCTS + "/" + productId + "/description"), Map.of("description", List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.description").isEmpty());
        assertThat(statusOf(productId)).isEqualTo("SOLD");
        perform(get(PRODUCTS + "/" + productId))
                .andExpect(jsonPath("$.data.top_notice").value("已售出：只能修改商品描述；订单中保存的是下单时的商品快照，修改不影响已有订单。"));
    }

    @Test
    @DisplayName("违规下架：上架 12007、删除 12008、下架 12409；保存只校验格式，但不能清空非草稿必须具备的字段")
    void violationOffProduct() throws Exception {
        long productId = insertProduct("VIOLATION_OFF", true);

        expectCode(post(PRODUCTS + "/" + productId + "/list"), 12007);
        expectCode(delete(PRODUCTS + "/" + productId), 12008);
        perform(post(PRODUCTS + "/" + productId + "/delist"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.current_status").value("VIOLATION_OFF"));
        perform(get(PRODUCTS + "/" + productId))
                .andExpect(jsonPath("$.data.top_notice").value("可以修改内容并保存；违规下架的商品需平台解除后才能上架"))
                .andExpect(jsonPath("$.data.violation_reason").value("商品描述含「宋代古砚」字样"))
                .andExpect(jsonPath("$.data.violation_at").value("2029-05-30T11:30:00+08:00"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.list").value("违规下架的商品需平台解除后才能上架"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delete").value("违规下架的商品不能删除"));

        Map<String, Object> body = saveBody(files("PRODUCT_IMAGE", 1));
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VIOLATION_OFF"))
                .andExpect(jsonPath("$.data.image_file_ids.length()").value(1));
        body.put("name", null);
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(12001))
                .andExpect(jsonPath("$.data.problems.length()").value(1))
                .andExpect(jsonPath("$.data.problems[0].field").value("name"));
    }

    @Test
    @DisplayName("重复点击只处理一次：第二次上架 → 12409（ON_SALE），第二次下架 → 12409（OFF_SHELF），草稿下架 → 12409（DRAFT）")
    void repeatedActionsReturnStatusChanged() throws Exception {
        long productId = insertProduct("DRAFT", false);
        long draft = insertProduct("DRAFT", false);

        perform(post(PRODUCTS + "/" + productId + "/list")).andExpect(status().isOk());
        perform(post(PRODUCTS + "/" + productId + "/list"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(12409))
                .andExpect(jsonPath("$.data.current_status").value("ON_SALE"));
        perform(post(PRODUCTS + "/" + productId + "/delist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OFF_SHELF"));
        perform(post(PRODUCTS + "/" + productId + "/delist"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.current_status").value("OFF_SHELF"));
        perform(post(PRODUCTS + "/" + draft + "/delist"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.current_status").value("DRAFT"));
        perform(post(PRODUCTS + "/" + productId + "/list")).andExpect(status().isOk());
        assertThat(lifecycle.events)
                .containsExactly(
                        productId + ":DRAFT->ON_SALE",
                        productId + ":ON_SALE->OFF_SHELF",
                        productId + ":OFF_SHELF->ON_SALE");
        assertThat(logsOf(productId))
                .as("重复点击被拒绝的请求不写日志")
                .containsExactly(
                        "PRODUCT_LIST {\"status\": \"DRAFT\"} {\"status\": \"ON_SALE\"}",
                        "PRODUCT_DELIST {\"status\": \"ON_SALE\"} {\"status\": \"OFF_SHELF\"}",
                        "PRODUCT_LIST {\"status\": \"OFF_SHELF\"} {\"status\": \"ON_SALE\"}");
        assertThat(logsOf(draft)).isEmpty();
        perform(get(PRODUCTS + "/" + productId))
                .andExpect(jsonPath("$.data.top_notice").value(startsWith("改价保存后")));
    }

    @Test
    @DisplayName("API-071 top_notice：草稿无；已下架提示可重新上架，孤品产生过订单时追加「请确认实物在手后再重新上架。」")
    void topNoticeByStatus() throws Exception {
        perform(get(PRODUCTS + "/" + insertProduct("DRAFT", false)))
                .andExpect(jsonPath("$.data.top_notice").isEmpty());
        perform(get(PRODUCTS + "/" + insertProduct("OFF_SHELF", false)))
                .andExpect(jsonPath("$.data.top_notice").value("已下架：可以修改全部字段并重新上架。"));
        perform(get(PRODUCTS + "/" + insertProduct("OFF_SHELF", true)))
                .andExpect(jsonPath("$.data.top_notice").value("已下架：可以修改全部字段并重新上架。请确认实物在手后再重新上架。"));
    }

    @Test
    @DisplayName("API-071 images 与 image_file_ids 按下标对应：文件已找不到的位置为 null，数组不缩短")
    void imagesStayAlignedWithFileIds() throws Exception {
        long productId = insertProduct("DRAFT", false);
        List<Long> fileIds = jdbc.queryForList(
                "SELECT file_id FROM prd_media WHERE product_id = ? ORDER BY sort_no", Long.class, productId);
        jdbc.update("DELETE FROM sys_file WHERE id = ?", fileIds.get(1));

        perform(get(PRODUCTS + "/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.image_file_ids.length()").value(3))
                .andExpect(jsonPath("$.data.images.length()").value(3))
                .andExpect(jsonPath("$.data.images[0].file_id").value(fileIds.get(0)))
                .andExpect(jsonPath("$.data.images[1]").isEmpty())
                .andExpect(jsonPath("$.data.images[2].file_id").value(fileIds.get(2)));
    }

    // ---- 归属、冻结与申请人 ----

    @Test
    @DisplayName("他店商品：详情与全部写接口都返回 12404，商品不变")
    void otherShopProductNotFound() throws Exception {
        String path = PRODUCTS + "/" + OTHER_SHOP_PRODUCT;
        expectCode(get(path), 12404);
        expectCode(json(put(path), saveBody(files("PRODUCT_IMAGE", 3))), 12404);
        expectCode(json(put(path + "/description"), Map.of("description", List.of())), 12404);
        expectCode(post(path + "/list"), 12404);
        expectCode(post(path + "/delist"), 12404);
        expectCode(delete(path), 12404);
        assertThat(statusOf(OTHER_SHOP_PRODUCT)).isEqualTo("ON_SALE");
        perform(get(PRODUCTS).param("page_size", "50"))
                .andExpect(jsonPath("$.data.items[*].product_id").value(not(hasItem((int) OTHER_SHOP_PRODUCT))));
    }

    @Test
    @DisplayName("店铺冻结：写接口一律 40303；列表与详情照常可查，全部写操作不可用，原因「店铺已冻结」")
    void frozenShopIsReadOnly() throws Exception {
        long productId = insertProduct("ON_SALE", false);
        jdbc.update("UPDATE shop SET status = 'FROZEN', frozen_reason = '资质过期', frozen_at = '2029-05-31 09:30:00'"
                + " WHERE id = 1");

        String path = PRODUCTS + "/" + productId;
        // 店铺拦截器先于请求体解析：格式错误的请求体同样得到 40303（coding-standards 6-15）
        expectCode(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content("{"), 40303);
        expectCode(json(put(path), Map.of("product_type", "SPECIAL", "price", "1.234")), 40303);
        expectCode(json(post(PRODUCTS), createBody(files("PRODUCT_IMAGE", 3))), 40303);
        expectCode(json(put(path), saveBody(files("PRODUCT_IMAGE", 3))), 40303);
        expectCode(json(put(path + "/description"), Map.of("description", List.of())), 40303);
        expectCode(post(path + "/list"), 40303);
        expectCode(post(path + "/delist"), 40303);
        expectCode(delete(path), 40303);
        assertThat(statusOf(productId)).isEqualTo("ON_SALE");

        perform(get(PRODUCTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shop_status").value("FROZEN"))
                .andExpect(jsonPath("$.data.items[0].product_id").value(productId))
                .andExpect(jsonPath("$.data.items[0].actions.can_edit").value(false))
                .andExpect(jsonPath("$.data.items[0].actions.can_delist").value(false))
                .andExpect(jsonPath("$.data.items[0].actions.disabled_reasons.delist")
                        .value("店铺已冻结"));
        // 冻结时：只为该状态存在的操作给原因，业务原因优先，另加 edit 键（api/product.md 4.2）
        perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.actions.can_edit").value(false))
                .andExpect(jsonPath("$.data.actions.can_list").value(false))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.edit").value("店铺已冻结"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delist").value("店铺已冻结"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delete").value("在售商品不能删除，需先下架"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.list").doesNotExist());
        long ordered = insertProduct("OFF_SHELF", true);
        perform(get(PRODUCTS + "/" + ordered))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.list").value("店铺已冻结"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delete").value("已产生订单的商品不能删除"))
                .andExpect(jsonPath("$.data.actions.disabled_reasons.delist").doesNotExist());
        assertThat(logsOf(productId)).isEmpty();
    }

    @Test
    @DisplayName("入驻申请人（还没有店铺）→ 40302")
    void applicantIsRejected() throws Exception {
        jdbc.update(
                "INSERT INTO acc_merchant (phone, password_hash) VALUES (?, ?)",
                APPLICANT_PHONE,
                new BCryptPasswordEncoder(4).encode(APPLICANT_PASSWORD));
        session = login(APPLICANT_PHONE, APPLICANT_PASSWORD);

        expectCode(get(PRODUCTS), 40302);
        expectCode(get(PRODUCTS + "/101"), 40302);
        expectCode(json(post(PRODUCTS), createBody(List.of())), 40302);
        // 先于请求体解析：格式错误的请求体同样得到 40302
        expectCode(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content("{"), 40302);
        expectCode(json(post(PRODUCTS), Map.of("product_type", "SPECIAL")), 40302);
    }

    // ---- 字段格式与文件 ----

    static Stream<Arguments> invalidForms() {
        String rare = "𪚥";
        return Stream.of(
                Arguments.of("product_type", "SPECIAL", "product_type", "INVALID_ENUM", "格式不正确"),
                Arguments.of("product_type", null, "product_type", "REQUIRED", "不能为空"),
                Arguments.of("category", "DESK", "category", "INVALID_ENUM", "格式不正确"),
                Arguments.of("name", "砚", "name", "LENGTH", "长度不符合要求"),
                Arguments.of("name", rare.repeat(61), "name", "LENGTH", "长度不符合要求"),
                Arguments.of("price", 6800, "price", "INVALID", "格式不正确"),
                Arguments.of("price", "1.234", "price", "INVALID", "格式不正确"),
                Arguments.of("price", "0.00", "price", "INVALID", "价格需在 0.01–999,999.99 元之间，最多两位小数"),
                Arguments.of("price", "1000000.00", "price", "INVALID", "价格需在 0.01–999,999.99 元之间，最多两位小数"),
                Arguments.of("attributes.length_mm", 0, "attributes.length_mm", "INVALID", "尺寸需为 1–2000 的整数（毫米）"),
                Arguments.of("attributes.height_mm", 2001, "attributes.height_mm", "INVALID", "尺寸需为 1–2000 的整数（毫米）"),
                Arguments.of("attributes.weight_g", 0, "attributes.weight_g", "INVALID", "重量需为正整数（克）"),
                Arguments.of("attributes.stone_type", "WUJIN", "attributes.stone_type", "INVALID_ENUM", "该类目不能选择此石种"),
                Arguments.of(
                        "attributes.stone_other_name",
                        "一二三四五六七八九十〇",
                        "attributes.stone_other_name",
                        "LENGTH",
                        "长度不符合要求"),
                Arguments.of("image_file_ids", List.of(1, 2, 1), "image_file_ids", "INVALID", "实物图不能重复"),
                Arguments.of(
                        "image_file_ids",
                        List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16),
                        "image_file_ids",
                        "LENGTH",
                        "实物图最多 15 张"),
                Arguments.of(
                        "description",
                        List.of(Map.of("type", "VIDEO")),
                        "description[0].type",
                        "INVALID_ENUM",
                        "格式不正确"),
                Arguments.of("description", List.of(textBlock("  ")), "description[0].text", "REQUIRED", "不能为空"),
                Arguments.of(
                        "description",
                        Stream.generate(() -> imageBlock(1)).limit(21).toList(),
                        "description",
                        "INVALID",
                        "商品描述配图最多 20 张"));
    }

    @ParameterizedTest(name = "{0} = {1} → {3}")
    @MethodSource("invalidForms")
    @DisplayName("API-072 字段格式不符 → 40001 + 字段路径，不建商品、不引用文件")
    void invalidFormIsRejected(String key, Object value, String field, String fieldCode, String message)
            throws Exception {
        Map<String, Object> body = createBody(files("PRODUCT_IMAGE", 3));
        setField(body, key, value);

        perform(json(post(PRODUCTS), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value(fieldCode))
                .andExpect(jsonPath("$.errors[0].message").value(message));
        assertThat(createdProducts()).isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM sys_file WHERE storage_key LIKE ? AND referenced_at IS NOT NULL",
                        Integer.class,
                        FILE_KEY_PREFIX + "%"))
                .isZero();
    }

    @Test
    @DisplayName("名称按码点计：60 个扩展区汉字可以保存")
    void nameCountsCodePoints() throws Exception {
        String name = "𪚥".repeat(60);
        Map<String, Object> body = createBody(files("PRODUCT_IMAGE", 3));
        body.put("name", "  " + name + "　");
        perform(json(post(PRODUCTS), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(name));
    }

    @Test
    @DisplayName("文件不是本人上传或用途不符 → 26007（file_id 为第一个不满足的文件），不建商品")
    void invalidFileReference() throws Exception {
        List<Long> images = files("PRODUCT_IMAGE", 3);
        long othersImage = file("PRODUCT_IMAGE", MERCHANT_QINGSHIJU_ID);
        long descriptionImage = file("DESCRIPTION_IMAGE", MERCHANT_MOSHIZHAI_ID);

        Map<String, Object> body = createBody(List.of(images.get(0), othersImage, images.get(1)));
        perform(json(post(PRODUCTS), body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(26007))
                .andExpect(jsonPath("$.data.file_id").value(othersImage));

        body = createBody(images);
        body.put("video_file_id", descriptionImage);
        perform(json(post(PRODUCTS), body))
                .andExpect(jsonPath("$.code").value(26007))
                .andExpect(jsonPath("$.data.file_id").value(descriptionImage));

        body = createBody(images);
        body.put("description", List.of(imageBlock(images.get(2))));
        perform(json(post(PRODUCTS), body))
                .andExpect(jsonPath("$.code").value(26007))
                .andExpect(jsonPath("$.data.file_id").value(images.get(2)));
        assertThat(createdProducts()).isZero();
    }

    @Test
    @DisplayName("切换类目：原类目专有属性被服务端清空，只保留新类目适用的属性")
    void switchingCategoryClearsAttributes() throws Exception {
        List<Long> images = files("PRODUCT_IMAGE", 3);
        long productId = create(createBody(images));
        long video = file("PRODUCT_VIDEO", MERCHANT_MOSHIZHAI_ID);

        Map<String, Object> body = saveBody(images);
        body.put("category", "ORNAMENT");
        body.put("video_file_id", video);
        setField(body, "attributes.material_name", " 端石 ");
        setField(body, "attributes.drainage_type", "DRAIN");
        perform(json(put(PRODUCTS + "/" + productId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("ORNAMENT"))
                .andExpect(jsonPath("$.data.attributes.material_name").value("端石"))
                .andExpect(jsonPath("$.data.attributes.stone_type").isEmpty())
                .andExpect(jsonPath("$.data.attributes.shape").isEmpty())
                .andExpect(jsonPath("$.data.attributes.is_box_included").isEmpty())
                .andExpect(jsonPath("$.data.attributes.drainage_type").isEmpty())
                .andExpect(jsonPath("$.data.attributes.length_mm").value(210))
                .andExpect(jsonPath("$.data.video_file_id").value(video))
                .andExpect(jsonPath("$.data.video.file_id").value(video));
        assertThat(jdbc.queryForMap(
                        "SELECT category, stone_type, shape, is_box_included, material_name FROM prd_product WHERE id = ?",
                        productId))
                .containsEntry("category", "ORNAMENT")
                .containsEntry("stone_type", null)
                .containsEntry("shape", null)
                .containsEntry("is_box_included", null)
                .containsEntry("material_name", "端石");
        assertThat(jdbc.queryForList(
                        "SELECT media_type FROM prd_media WHERE product_id = ? ORDER BY media_type, sort_no",
                        String.class,
                        productId))
                .containsExactly("IMAGE", "IMAGE", "IMAGE", "VIDEO");
    }

    @Test
    @DisplayName("API-074 仅改描述：去首尾空白，图片块附文件对象；传空数组清空描述；配图超过 20 张 → 40001")
    void updateDescriptionOnly() throws Exception {
        long productId = insertProduct("ON_SALE", false);
        long image = file("DESCRIPTION_IMAGE", MERCHANT_MOSHIZHAI_ID);
        CLOCK.advance(Duration.ofMinutes(5));

        perform(json(
                        put(PRODUCTS + "/" + productId + "/description"),
                        Map.of("description", List.of(textBlock(" 端石温润 "), imageBlock(image)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.product_id").value(productId))
                .andExpect(jsonPath("$.data.description[0].text").value("端石温润"))
                .andExpect(jsonPath("$.data.description[1].file_id").value(image))
                .andExpect(jsonPath("$.data.description[1].image.file_id").value(image))
                .andExpect(jsonPath("$.data.updated_at").value("2029-06-01T10:05:00+08:00"));
        String stored =
                jdbc.queryForObject("SELECT description FROM prd_product WHERE id = ?", String.class, productId);
        assertThat(jsonMapper.readTree(stored))
                .isEqualTo(jsonMapper.readTree(
                        "[{\"type\":\"TEXT\",\"text\":\"端石温润\"},{\"type\":\"IMAGE\",\"file_id\":" + image + "}]"));

        perform(json(put(PRODUCTS + "/" + productId + "/description"), Map.of("description", List.of())))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT description FROM prd_product WHERE id = ?", String.class, productId))
                .isNull();

        Map<String, Object> missing = new LinkedHashMap<>();
        missing.put("description", null);
        perform(json(put(PRODUCTS + "/" + productId + "/description"), missing))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"))
                .andExpect(jsonPath("$.errors[0].code").value("REQUIRED"));
        perform(json(
                        put(PRODUCTS + "/" + productId + "/description"),
                        Map.of(
                                "description",
                                Stream.generate(() -> imageBlock(image))
                                        .limit(21)
                                        .toList())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("商品描述配图最多 20 张"));
    }

    @Test
    @DisplayName("库中描述块的 type 不认识时读取报错（50000），不当作文字块静默展示")
    void unknownStoredDescriptionTypeIsNotSwallowed() throws Exception {
        long productId = insertProduct("DRAFT", false);
        jdbc.update(
                "UPDATE prd_product SET description = '[{\"type\":\"VIDEO\",\"text\":\"x\"}]' WHERE id = ?", productId);

        expectCode(get(PRODUCTS + "/" + productId), 50000);
    }

    // ---- 列表 ----

    @Test
    @DisplayName("API-070 按更新时间倒序分页；状态页签与计数（不含已删除）；越界页返回最后一页；非法状态与每页条数 → 40001")
    void listPagingAndCounts() throws Exception {
        long older = insertProduct("DRAFT", false);
        CLOCK.advance(Duration.ofMinutes(1));
        long newer = insertProduct("DRAFT", false);
        long deleted = insertProduct("DELETED", false);
        Map<String, Long> expected = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbc.queryForList(
                "SELECT status, COUNT(*) AS cnt FROM prd_product WHERE shop_id = 1 AND status <> 'DELETED' GROUP BY status")) {
            expected.put((String) row.get("status"), ((Number) row.get("cnt")).longValue());
        }
        long all = expected.values().stream().mapToLong(Long::longValue).sum();

        perform(get(PRODUCTS).param("status", "DRAFT").param("page_size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(expected.get("DRAFT")))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.page_size").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].product_id").value(newer))
                .andExpect(jsonPath("$.data.status_counts.ALL").value(all))
                .andExpect(jsonPath("$.data.status_counts.DRAFT").value(expected.get("DRAFT")))
                .andExpect(jsonPath("$.data.status_counts.ON_SALE").value(expected.get("ON_SALE")))
                .andExpect(jsonPath("$.data.status_counts.LOCKED").value(expected.getOrDefault("LOCKED", 0L)))
                .andExpect(jsonPath("$.data.status_counts.VIOLATION_OFF")
                        .value(expected.getOrDefault("VIOLATION_OFF", 0L)))
                .andExpect(jsonPath("$.data.status_counts.DELETED").doesNotExist());
        perform(get(PRODUCTS).param("status", "DRAFT").param("page_size", "1").param("page", "2"))
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.items[0].product_id").value(older));
        perform(get(PRODUCTS).param("status", "DRAFT").param("page_size", "1").param("page", "999"))
                .andExpect(jsonPath("$.data.page").value(expected.get("DRAFT")))
                .andExpect(jsonPath("$.data.items.length()").value(1));
        perform(get(PRODUCTS).param("page_size", "50"))
                .andExpect(jsonPath("$.data.total").value(all))
                .andExpect(jsonPath("$.data.page_size").value(50))
                .andExpect(jsonPath("$.data.items[*].product_id").value(not(hasItem((int) deleted))));

        assertField(get(PRODUCTS).param("status", "DELETED"), "status", "INVALID_ENUM");
        assertField(get(PRODUCTS).param("status", "draft"), "status", "INVALID_ENUM");
        assertField(get(PRODUCTS).param("page_size", "51"), "page_size", "INVALID");
        assertField(get(PRODUCTS).param("page", "0"), "page", "INVALID");
    }

    @Test
    @DisplayName("标准品（种子 107）：详情只读回填规格与 SKU、七天无理由「支持」，列表为「¥最低价 起」与合计库存；保存属于功能未开放（40401，S2）")
    void standardProductIsReadOnly() throws Exception {
        perform(get(PRODUCTS + "/107"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.product_type").value("STANDARD"))
                .andExpect(jsonPath("$.data.price").isEmpty())
                .andExpect(jsonPath("$.data.specs.length()").value(1))
                .andExpect(jsonPath("$.data.specs[0].name").value("尺寸"))
                .andExpect(jsonPath("$.data.specs[0].values[1].value_name").value("8 寸（267×178×30 毫米）"))
                .andExpect(jsonPath("$.data.specs[0].values[1].is_referenced").value(false))
                .andExpect(jsonPath("$.data.skus.length()").value(2))
                .andExpect(jsonPath("$.data.skus[0].sku_id").value(1101))
                .andExpect(jsonPath("$.data.skus[0].spec_values[0]").value("6 寸（200×133×25 毫米）"))
                .andExpect(jsonPath("$.data.skus[0].spec_value_ids[0]").value(11))
                .andExpect(jsonPath("$.data.skus[0].price").value("168.00"))
                .andExpect(jsonPath("$.data.skus[0].stock").value(38))
                .andExpect(jsonPath("$.data.seven_day_return.is_supported").value(true))
                .andExpect(jsonPath("$.data.stock_fixed_note").isEmpty());
        perform(get(PRODUCTS).param("status", "ON_SALE").param("page_size", "50"))
                .andExpect(
                        jsonPath("$.data.items[?(@.product_id == 107)].price").value(hasItem("168.00")))
                .andExpect(jsonPath("$.data.items[?(@.product_id == 107)].is_price_from")
                        .value(hasItem(true)))
                .andExpect(jsonPath("$.data.items[?(@.product_id == 107)].stock_summary.total")
                        .value(hasItem(53)))
                .andExpect(jsonPath("$.data.items[?(@.product_id == 107)].stock_summary.sku_count")
                        .value(hasItem(2)))
                .andExpect(jsonPath("$.data.items[?(@.product_id == 107)].stock_summary.is_fixed")
                        .value(hasItem(false)));

        // 1A 标准品写入属于「功能未开放」→ 40401（api/product.md 1 节）：无 data、无字段错误
        expectNotOpen(json(put(PRODUCTS + "/107"), saveBody(files("PRODUCT_IMAGE", 3))));
        assertThat(jdbc.queryForObject("SELECT name FROM prd_product WHERE id = 107", String.class))
                .isEqualTo("端石 · 素面淌池砚（习字款）");
        // API-073 先判归属：他店 / 不存在的商品仍是 12404
        expectCode(json(put(PRODUCTS + "/999999999"), saveBody(List.of())), 12404);
    }

    @Test
    @DisplayName("API-072 新建标准品 → 40401（无 data、无字段错误），先于 service 内的格式检查；不建商品、不引用文件")
    void creatingStandardProductIsNotOpen() throws Exception {
        Map<String, Object> body = createBody(files("PRODUCT_IMAGE", 3));
        body.put("product_type", "STANDARD");
        expectNotOpen(json(post(PRODUCTS), body));
        body.put("image_file_ids", List.of(1, 2, 1));
        expectNotOpen(json(post(PRODUCTS), body));

        assertThat(createdProducts()).isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM sys_file WHERE storage_key LIKE ? AND referenced_at IS NOT NULL",
                        Integer.class,
                        FILE_KEY_PREFIX + "%"))
                .isZero();
    }

    // ---- 枚举入参的严格性（coding-standards 6-2）----

    static Stream<Arguments> nonCanonicalEnums() {
        return Stream.of("unique", "inkstone", "duan", "text", 0, "")
                .flatMap(value -> Stream.of("product_type", "category", "attributes.stone_type", "description[0].type")
                        .map(field -> Arguments.of(field, value)));
    }

    @ParameterizedTest(name = "{0} = \"{1}\"")
    @MethodSource("nonCanonicalEnums")
    @DisplayName("枚举入参只接受编码原文：小写、数字下标、空串、未知值都是 40001 INVALID_ENUM，字段为 JSON 路径")
    void enumsAreStrict(String field, Object value) throws Exception {
        Map<String, Object> body = createBody(files("PRODUCT_IMAGE", 3));
        if (field.startsWith("description")) {
            body.put("description", List.of(Map.of("type", value, "text", "端石")));
        } else {
            setField(body, field, value);
        }

        perform(json(post(PRODUCTS), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
        assertThat(createdProducts()).isZero();
    }

    // ---- 并发：先完成者为准，锁内按最新数据判定（api/product.md 1 节「并发」，CR-T-014 问题 1）----

    @Test
    @DisplayName("并发保存同一草稿：另一事务持锁期间建了 SKU 并提交，被阻塞的保存按最新数据改价，不再撞唯一键（50000）")
    void concurrentDraftSaveSeesSkuCommittedWhileWaiting() throws Exception {
        long productId = insertProduct("DRAFT", false);
        jdbc.update("DELETE FROM prd_sku WHERE product_id = ?", productId);

        MvcResult result = whileAnotherTransactionHoldsLock(
                productId,
                () -> jdbc.update("INSERT INTO prd_sku (product_id, price, stock) VALUES (?, 500.00, 1)", productId),
                json(put(PRODUCTS + "/" + productId), saveBody(files("PRODUCT_IMAGE", 3))));

        assertThat(result.getResponse().getStatus())
                .as(result.getResponse().getContentAsString())
                .isEqualTo(200);
        assertThat(skuCount(productId)).isEqualTo(1);
        assertThat(priceOf(productId)).isEqualByComparingTo("6800.00");
        assertThat(logsOf(productId)).as("草稿改价不写日志").isEmpty();
    }

    @Test
    @DisplayName("并发上架：另一事务持锁期间删掉一张实物图与 SKU 并提交，被阻塞的上架按最新数据检查必填 → 12001，保持草稿")
    void concurrentListingChecksLatestMediaAndSku() throws Exception {
        long productId = insertProduct("DRAFT", false);

        MvcResult result = whileAnotherTransactionHoldsLock(
                productId,
                () -> {
                    jdbc.update("DELETE FROM prd_media WHERE product_id = ? AND sort_no = 3", productId);
                    jdbc.update("DELETE FROM prd_sku WHERE product_id = ?", productId);
                },
                post(PRODUCTS + "/" + productId + "/list"));

        String body = result.getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(body, "$.code")).as(body).isEqualTo(12001);
        List<String> fields = JsonPath.read(body, "$.data.problems[*].field");
        assertThat(fields).containsExactly("image_file_ids", "price");
        assertThat(statusOf(productId)).isEqualTo("DRAFT");
        assertThat(lifecycle.events).isEmpty();
        assertThat(logsOf(productId)).isEmpty();
    }

    @Test
    @DisplayName("REQ-008 异常 下架与下单并发：买家先锁定（持锁改为已锁定并提交），被阻塞的下架读到已锁定 → 12003，商品保持已锁定")
    void delistRacingBuyerLockReturnsLocked() throws Exception {
        long productId = insertProduct("ON_SALE", false);

        MvcResult result = whileAnotherTransactionHoldsLock(
                productId,
                () -> jdbc.update("UPDATE prd_product SET status = 'LOCKED' WHERE id = ?", productId),
                post(PRODUCTS + "/" + productId + "/delist"));

        String body = result.getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(body, "$.code")).as(body).isEqualTo(12003);
        assertThat(statusOf(productId)).isEqualTo("LOCKED");
        assertThat(lifecycle.events).isEmpty();
        assertThat(logsOf(productId)).isEmpty();
    }

    // ---- 工具 ----

    /** 记录商品状态变化通知（{@link ProductLifecycleListener}）。 */
    static class RecordingLifecycleListener implements ProductLifecycleListener {

        final List<String> events = new CopyOnWriteArrayList<>();

        @Override
        public void onStatusChanged(long productId, ProductStatus from, ProductStatus to) {
            events.add(productId + ":" + from + "->" + to);
        }
    }

    @TestConfiguration
    static class LifecycleListenerConfig {

        @Bean
        RecordingLifecycleListener recordingLifecycleListener() {
            return new RecordingLifecycleListener();
        }
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.cookie(session));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body));
    }

    private void expectCode(MockHttpServletRequestBuilder request, int code) throws Exception {
        String body = perform(request).andReturn().getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(body, "$.code")).as(body).isEqualTo(code);
    }

    private void expectNotOpen(MockHttpServletRequestBuilder request) throws Exception {
        perform(request)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401))
                .andExpect(jsonPath("$.message").value("请求的内容不存在"))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    /**
     * 另一事务先锁住商品行（{@code SELECT … FOR UPDATE}，相当于另一个写请求或买家下单），在锁内执行 {@code changes}；被测请求开始后在该行锁上
     * 等待，确认等待后另一事务提交，返回被测请求的响应。
     */
    private MvcResult whileAnotherTransactionHoldsLock(
            long productId, Runnable changes, MockHttpServletRequestBuilder request) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch locked = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            Future<?> holder = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                jdbc.queryForObject("SELECT id FROM prd_product WHERE id = ? FOR UPDATE", Long.class, productId);
                changes.run();
                locked.countDown();
                try {
                    assertThat(release.await(30, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }));
            assertThat(locked.await(30, TimeUnit.SECONDS)).isTrue();
            Future<MvcResult> blocked = executor.submit(() -> perform(request).andReturn());
            Poll.until(Duration.ofSeconds(30), "请求在商品行锁上等待", () -> blocked.isDone() || waitingForRowLock());
            assertThat(blocked.isDone()).as("请求应在商品行锁上等待").isFalse();
            release.countDown();
            holder.get(30, TimeUnit.SECONDS);
            return blocked.get(60, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    /** 有其他连接正在执行商品行的加锁读（本账号的连接对自己可见，不需要 PROCESS 权限）。 */
    private boolean waitingForRowLock() {
        return jdbc.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.PROCESSLIST WHERE ID <> CONNECTION_ID()"
                                + " AND INFO LIKE '%prd_product%FOR UPDATE%'",
                        Integer.class)
                > 0;
    }

    private void assertField(MockHttpServletRequestBuilder request, String field, String fieldCode) throws Exception {
        perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value(fieldCode));
    }

    private Cookie login(String phone, String password) throws Exception {
        String body = "{\"login_method\":\"PASSWORD\",\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, password);
        return mockMvc.perform(
                        post(LOGIN).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("INK_M_SID");
    }

    private long create(Map<String, Object> body) throws Exception {
        String response = perform(json(post(PRODUCTS), body))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(response, "$.data.product_id")).longValue();
    }

    /** API-072 完整的砚台孤品（与 api/product.md 请求示例同形）。 */
    private static Map<String, Object> createBody(List<Long> images) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("product_type", "UNIQUE");
        body.putAll(saveBody(images));
        return body;
    }

    /** API-073 完整的砚台孤品。 */
    private static Map<String, Object> saveBody(List<Long> images) {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("stone_type", "DUAN");
        attributes.put("stone_other_name", null);
        attributes.put("length_mm", 210);
        attributes.put("width_mm", 150);
        attributes.put("height_mm", 32);
        attributes.put("weight_g", 1250);
        attributes.put("shape", "随形");
        attributes.put("is_box_included", true);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "INKSTONE");
        body.put("name", "端溪麻子坑 蝠寿双全随形砚");
        body.put("image_file_ids", images);
        body.put("video_file_id", null);
        body.put("attributes", attributes);
        body.put("description", List.of(textBlock("端溪麻子坑石")));
        body.put("is_photo_pledged", true);
        body.put("price", "6800.00");
        return body;
    }

    /** 按 {@code a.b} 路径设置请求体字段。 */
    @SuppressWarnings("unchecked")
    private static void setField(Map<String, Object> body, String key, Object value) {
        int dot = key.indexOf('.');
        if (dot < 0) {
            body.put(key, value);
        } else {
            ((Map<String, Object>) body.get(key.substring(0, dot))).put(key.substring(dot + 1), value);
        }
    }

    private static Map<String, Object> textBlock(String text) {
        return Map.of("type", "TEXT", "text", text);
    }

    private static Map<String, Object> imageBlock(long fileId) {
        return Map.of("type", "IMAGE", "file_id", fileId);
    }

    private List<Long> files(String purpose, int count) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(file(purpose, MERCHANT_MOSHIZHAI_ID));
        }
        return ids;
    }

    /** 已上传、尚未被引用的公开文件（用途对应的种子写法同 demo 种子）。 */
    private long file(String purpose, long uploaderId) {
        boolean video = "PRODUCT_VIDEO".equals(purpose);
        String key = FILE_KEY_PREFIX + UUID.randomUUID();
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO sys_file (storage_key, visibility, purpose, mime_type, size_bytes, width, height,"
                                    + " duration_sec, sha256, thumb_key, uploader_type, uploader_id)"
                                    + " VALUES (?, 'PUBLIC', ?, ?, 600000, ?, ?, ?, REPEAT('0', 64), ?, 'MERCHANT', ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    statement.setString(1, key + (video ? ".mp4" : ".jpg"));
                    statement.setString(2, purpose);
                    statement.setString(3, video ? "video/mp4" : "image/jpeg");
                    statement.setObject(4, video ? null : 1600);
                    statement.setObject(5, video ? null : 1200);
                    statement.setObject(6, video ? 30 : null);
                    statement.setString(7, video ? null : FILE_KEY_PREFIX + "thumb/" + UUID.randomUUID());
                    statement.setLong(8, uploaderId);
                    return statement;
                },
                keys);
        return keys.getKey().longValue();
    }

    /** 墨石斋的完整砚台孤品：3 张实物图、价格 1000.00 的 SKU；违规下架带原因与时刻。 */
    private long insertProduct(String status, boolean everOrdered) {
        boolean violation = "VIOLATION_OFF".equals(status);
        LocalDateTime now = LocalDateTime.now(CLOCK);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO prd_product (shop_id, product_type, category, name, status, stone_type, length_mm,"
                                    + " width_mm, height_mm, is_photo_pledged, is_ever_ordered, violation_reason, violation_at,"
                                    + " created_at, updated_at)"
                                    + " VALUES (1, 'UNIQUE', 'INKSTONE', '测试砚', ?, 'DUAN', 200, 150, 30, 1, ?, ?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    statement.setString(1, status);
                    statement.setBoolean(2, everOrdered);
                    statement.setString(3, violation ? "商品描述含「宋代古砚」字样" : null);
                    statement.setString(4, violation ? "2029-05-30 11:30:00" : null);
                    statement.setObject(5, now);
                    statement.setObject(6, now);
                    return statement;
                },
                keys);
        long productId = keys.getKey().longValue();
        List<Long> images = files("PRODUCT_IMAGE", 3);
        for (int i = 0; i < images.size(); i++) {
            jdbc.update(
                    "INSERT INTO prd_media (product_id, media_type, file_id, sort_no) VALUES (?, 'IMAGE', ?, ?)",
                    productId,
                    images.get(i),
                    i + 1);
        }
        jdbc.update("INSERT INTO prd_sku (product_id, price, stock) VALUES (?, 1000.00, 1)", productId);
        return productId;
    }

    /** 该商品的操作日志：「动作 前值 后值」（没有值时为 -），按写入顺序。 */
    private List<String> logsOf(long productId) {
        return jdbc.queryForList(
                "SELECT CONCAT(action, ' ', COALESCE(CAST(before_value AS CHAR), '-'), ' ',"
                        + " COALESCE(CAST(after_value AS CHAR), '-'))"
                        + " FROM sys_operation_log WHERE target_type = 'PRODUCT' AND target_id = ? ORDER BY id",
                String.class,
                productId);
    }

    private String statusOf(long productId) {
        return jdbc.queryForObject("SELECT status FROM prd_product WHERE id = ?", String.class, productId);
    }

    private BigDecimal priceOf(long productId) {
        return jdbc.queryForObject("SELECT price FROM prd_sku WHERE product_id = ?", BigDecimal.class, productId);
    }

    private int skuCount(long productId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM prd_sku WHERE product_id = ?", Integer.class, productId);
    }

    private int createdProducts() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM prd_product WHERE id > ?", Integer.class, productIdFloor);
    }
}
