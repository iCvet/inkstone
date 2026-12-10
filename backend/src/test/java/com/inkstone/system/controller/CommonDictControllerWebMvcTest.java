package com.inkstone.system.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.dict.DictRegistry;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.support.MutableClock;
import com.inkstone.system.service.DictQueryService;
import com.inkstone.trade.service.TradeDictContributor;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CommonDictController.class)
@Import({ApiResponses.class, DictQueryService.class, CommonDictControllerWebMvcTest.Config.class})
class CommonDictControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("API-395 不传 types 返回全部字典：编码、中文名、顺序、附加文字；Cache-Control public, max-age=3600")
    void returnsAllDicts() throws Exception {
        mockMvc.perform(get("/api/v1/common/dicts"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=3600, public"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.dicts.ORDER_STATUS[0].code").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.dicts.ORDER_STATUS[0].label").value("待支付"))
                .andExpect(jsonPath("$.data.dicts.ORDER_STATUS[0].sort").value(1))
                .andExpect(jsonPath("$.data.dicts.CANCEL_REASON[0].extra.buyer_label")
                        .value("不想买了"));
    }

    @Test
    @DisplayName("API-395 types 逗号分隔：只返回所列类型（重复项只出现一次）")
    void selectsTypes() throws Exception {
        mockMvc.perform(get("/api/v1/common/dicts").param("types", "CANCEL_REASON, CANCEL_REASON"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dicts.ORDER_STATUS").doesNotExist())
                .andExpect(jsonPath("$.data.dicts.CANCEL_REASON").isArray());
    }

    @Test
    @DisplayName("API-395 R1 types 中有不在白名单的类型（含空项）→ 40001，field = types")
    void rejectsUnknownType() throws Exception {
        for (String types : List.of("ORDER_STATUS,NOPE", "order_status", "ORDER_STATUS,")) {
            mockMvc.perform(get("/api/v1/common/dicts").param("types", types))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(40001))
                    .andExpect(jsonPath("$.data").isEmpty())
                    .andExpect(jsonPath("$.errors[*].field", contains("types")))
                    .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
        }
    }

    @TestConfiguration
    static class Config {

        @Bean
        Clock clock() {
            return MutableClock.at("2026-11-21T14:35:12");
        }

        @Bean
        DictRegistry dictRegistry() {
            return new DictRegistry(List.of(new TradeDictContributor()));
        }
    }
}
