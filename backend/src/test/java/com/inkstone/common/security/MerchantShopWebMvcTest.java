package com.inkstone.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.WebMvcConfig;
import com.inkstone.support.MutableClock;
import jakarta.servlet.http.Cookie;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家端店铺拦截器（coding-standards 6-15 必测项）：真实的 {@link SecurityConfig} 装配，会话与店铺端口用替身。申请人 / 冻结店铺提交格式错误的
 * 请求体先得到 40302 / 40303（先于请求体解析）；未登录先 40101；冻结店铺读接口照常；未标注的接口不受影响；漏标注解时参数解析报错。
 */
@WebMvcTest(controllers = {MerchantShopWebMvcTest.ShopController.class, MerchantShopWebMvcTest.PlainController.class})
@TestPropertySource(properties = "inkstone.security.allowed-origins=http://localhost:5173")
@Import({
    ApiResponses.class,
    WebMvcConfig.class,
    SecurityConfig.class,
    MerchantShopWebMvcTest.Config.class,
    MerchantShopWebMvcTest.ShopController.class,
    MerchantShopWebMvcTest.PlainController.class
})
class MerchantShopWebMvcTest {

    private static final String BASE = "/api/v1/merchant/sample-shop";
    private static final String ORIGIN = "http://localhost:5173";

    /** 会话令牌 → 商家账号：申请人（没有店铺）、冻结店铺、营业中店铺。 */
    private static final Map<String, Long> ACCOUNTS = Map.of("applicant", 1L, "frozen", 2L, "open", 3L);

    private static final Map<Long, ShopAccess> SHOPS =
            Map.of(2L, new ShopAccess(20, "冻结斋", true), 3L, new ShopAccess(30, "墨石斋", false));

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void clearLookups() {
        Config.LOOKUPS.clear();
    }

    @Test
    @DisplayName("未登录 → 40101，先于 40302，且不查店铺")
    void unauthenticatedBeforeShop() throws Exception {
        mockMvc.perform(write(BASE + "/items", "{"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(get(BASE + "/items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        assertThat(Config.LOOKUPS).isEmpty();
    }

    @Test
    @DisplayName("申请人（没有店铺）+ 格式错误的请求体 → 40302；读接口同样 40302")
    void applicantBeforeBodyFormat() throws Exception {
        for (String body : List.of("{", "{\"price\": \"1e3\"}", "{}")) {
            mockMvc.perform(write(BASE + "/items", body).cookie(session("applicant")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40302))
                    .andExpect(jsonPath("$.errors").doesNotExist());
        }
        mockMvc.perform(get(BASE + "/items").cookie(session("applicant")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40302));
    }

    @Test
    @DisplayName("冻结店铺 + 格式错误的请求体 / 查询参数 → 40303（先于 40001）")
    void frozenBeforeBodyFormat() throws Exception {
        for (String body : List.of("{", "{\"price\": \"1e3\"}", "{}")) {
            mockMvc.perform(write(BASE + "/items", body).cookie(session("frozen")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40303))
                    .andExpect(jsonPath("$.errors").doesNotExist());
        }
        mockMvc.perform(post(BASE + "/items/reprice")
                        .param("min_price", "1e3")
                        .cookie(session("frozen"))
                        .header("Origin", ORIGIN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40303));
    }

    @Test
    @DisplayName("冻结店铺的读接口 → 200，拿到店铺与冻结标志；方法上的 @RequiresShop 覆盖类上的 writable")
    void frozenShopCanRead() throws Exception {
        mockMvc.perform(get(BASE + "/items").cookie(session("frozen")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shop_id").value(20))
                .andExpect(jsonPath("$.data.frozen").value(true));
    }

    @Test
    @DisplayName("营业中店铺：格式错误照常 40001；格式正确时把店铺注入处理方法")
    void openShopPassesThrough() throws Exception {
        mockMvc.perform(write(BASE + "/items", "{}").cookie(session("open")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("price"));
        mockMvc.perform(write(BASE + "/items", "{\"price\": \"12.50\"}").cookie(session("open")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shop_id").value(30))
                .andExpect(jsonPath("$.data.shop_name").value("墨石斋"))
                .andExpect(jsonPath("$.data.frozen").value(false));
        assertThat(Config.LOOKUPS).containsExactly(3L, 3L);
    }

    @Test
    @DisplayName("未标注 @RequiresShop 的商家端接口不受影响：申请人照常访问，不查店铺")
    void unannotatedEndpointUnaffected() throws Exception {
        mockMvc.perform(get(BASE + "/plain").cookie(session("applicant")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seen").value("1"));
        assertThat(Config.LOOKUPS).isEmpty();
    }

    @Test
    @DisplayName("声明了 ShopAccess 参数却漏标 @RequiresShop：参数解析报错（50000），不会以空店铺执行")
    void missingAnnotationFailsLoudly() throws Exception {
        mockMvc.perform(get(BASE + "/unannotated-shop").cookie(session("open")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(50000));
    }

    private static MockHttpServletRequestBuilder write(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body).header("Origin", ORIGIN);
    }

    private static Cookie session(String token) {
        return new Cookie("INK_M_SID", token);
    }

    @RestController
    @RequiresShop(writable = true)
    static class ShopController {

        record Seen(long shopId, String shopName, boolean frozen) {}

        @RequiresShop
        @GetMapping(BASE + "/items")
        Seen list(ShopAccess shop) {
            return seen(shop);
        }

        @PostMapping(BASE + "/items")
        Seen create(ShopAccess shop, @Valid @RequestBody FormRequest request) {
            return seen(shop);
        }

        @PostMapping(BASE + "/items/reprice")
        Seen reprice(ShopAccess shop, @MoneyInput @RequestParam("min_price") BigDecimal minPrice) {
            return seen(shop);
        }

        private static Seen seen(ShopAccess shop) {
            return new Seen(shop.shopId(), shop.shopName(), shop.frozen());
        }
    }

    /** 请求体（(d) 规则：@RequestBody 类型以 Request 结尾）。 */
    record FormRequest(@NotNull @MoneyInput BigDecimal price) {}

    @RestController
    static class PlainController {

        record Seen(String seen) {}

        @GetMapping(BASE + "/plain")
        Seen plain(CurrentUser user) {
            return new Seen(String.valueOf(user.accountId()));
        }

        @GetMapping(BASE + "/unannotated-shop")
        Seen unannotated(ShopAccess shop) {
            return new Seen(String.valueOf(shop.shopId()));
        }
    }

    @TestConfiguration
    static class Config {

        /** 店铺端口被调用时的账号。 */
        static final List<Long> LOOKUPS = new CopyOnWriteArrayList<>();

        @Bean
        Clock clock() {
            return MutableClock.at("2026-12-18T10:00:00");
        }

        @Bean
        SessionResolver sessionResolver() {
            return (accountType, digest, refreshActivity) -> ACCOUNTS.entrySet().stream()
                    .filter(entry -> SecureTokens.digest(entry.getKey()).equals(digest))
                    .findFirst()
                    .<SessionLookup>map(
                            entry -> new SessionLookup.Active(new CurrentUser(accountType, entry.getValue(), digest)))
                    .orElseGet(SessionLookup.NotFound::new);
        }

        @Bean
        MerchantShopResolver merchantShopResolver() {
            return accountId -> {
                LOOKUPS.add(accountId);
                return Optional.ofNullable(SHOPS.get(accountId));
            };
        }
    }
}
