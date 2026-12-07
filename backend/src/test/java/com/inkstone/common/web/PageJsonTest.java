package com.inkstone.common.web;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 分页结构序列化（api.md 1.5）。 */
@JsonTest
class PageJsonTest {

    @Autowired
    private JsonMapper mapper;

    record Summary(BigDecimal totalAmount, int count) {}

    @Test
    @DisplayName("页码分页：items、total、page、page_size")
    void pageResult() {
        JsonNode node = mapper.valueToTree(PageResult.of(List.of("a", "b"), 42, new PageQuery(3, 20)));

        assertFields(node, "items", "total", "page", "page_size");
        assertThat(node.get("total").asLong()).isEqualTo(42);
        assertThat(node.get("page").asInt()).isEqualTo(3);
        assertThat(node.get("page_size").asInt()).isEqualTo(20);
        assertThat(node.get("items")).hasSize(2);
    }

    @Test
    @DisplayName("带汇总的分页：summary 为对象，金额 2 位小数字符串")
    void summarizedPageResult() {
        JsonNode node = mapper.valueToTree(
                SummarizedPageResult.of(List.of(), 0, new PageQuery(1, 20), new Summary(new BigDecimal("12.5"), 3)));

        assertFields(node, "items", "total", "page", "page_size", "summary");
        assertThat(node.get("summary").get("total_amount").asString()).isEqualTo("12.50");
        assertThat(node.get("summary").get("count").asInt()).isEqualTo(3);
    }

    @Test
    @DisplayName("游标分页：不返回 total，has_more_before / has_more_after 二者只出现一个")
    void cursorPage() {
        JsonNode before = mapper.valueToTree(CursorPage.before(List.of(1, 2), true));
        JsonNode after = mapper.valueToTree(CursorPage.after(List.of(), false));

        assertFields(before, "items", "has_more_before");
        assertThat(before.get("has_more_before").asBoolean()).isTrue();
        assertFields(after, "items", "has_more_after");
        assertThat(after.get("has_more_after").asBoolean()).isFalse();
    }
}
