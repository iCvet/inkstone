package com.inkstone.system.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.dict.DictEnums;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.json.JsonMapper;

/** 业务参数编码在 JSON 中为 P-01 形式（database.md 5.16）。 */
@JsonTest
class ParamCodeJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("序列化与反序列化都使用带连字符的编码")
    void jsonUsesCode() {
        assertThat(mapper.writeValueAsString(ParamCode.P08)).isEqualTo("\"P-08\"");
        assertThat(mapper.readValue("\"P-01\"", ParamCode.class)).isEqualTo(ParamCode.P01);
        assertThat(DictEnums.find(ParamCode.class, "P-09")).contains(ParamCode.P09);
        assertThat(DictEnums.find(ParamCode.class, "P09")).isEmpty();
    }
}
