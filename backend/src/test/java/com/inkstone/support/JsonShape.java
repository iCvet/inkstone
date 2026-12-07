package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 共享结构序列化测试：按分册字段表断言 JSON 对象的字段名集合与顺序无关地逐字一致。 */
public final class JsonShape {

    private JsonShape() {}

    /** 序列化为 JSON 树。 */
    public static JsonNode toTree(JsonMapper mapper, Object value) {
        return mapper.valueToTree(value);
    }

    /** 断言对象恰好包含给定字段（多一个、少一个都失败）。 */
    public static void assertFields(JsonNode node, String... expected) {
        assertThat(node.isObject()).as("应为 JSON 对象：%s", node).isTrue();
        List<String> actual = new ArrayList<>(node.propertyNames());
        assertThat(actual).as("字段名与分册字段表一致：%s", node).containsExactlyInAnyOrder(expected);
    }
}
