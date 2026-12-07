package com.inkstone.system.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.FileVisibility;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** system 共享结构序列化（api/system.md 4.1、4.3）。 */
@JsonTest
class SystemSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    static FileRef image() {
        return new FileRef(
                71L,
                FilePurpose.PRODUCT_IMAGE,
                FileVisibility.PUBLIC,
                "/files/pub/g1.jpg",
                "/files/pub/g1_800.jpg",
                "/files/pub/g1_400.jpg",
                "image/jpeg",
                123456,
                1600,
                1200,
                null);
    }

    @Test
    @DisplayName("FileRef 字段与 system.md 4.1 一致")
    void fileRef() {
        JsonNode node = mapper.valueToTree(image());

        assertFields(
                node,
                "file_id",
                "purpose",
                "visibility",
                "url",
                "thumb_url",
                "thumb_small_url",
                "mime_type",
                "size_bytes",
                "width",
                "height",
                "duration_sec");
        assertThat(node.get("purpose").asString()).isEqualTo("PRODUCT_IMAGE");
        assertThat(node.get("duration_sec").isNull()).isTrue();
    }

    @Test
    @DisplayName("FileRef 精简形式：file_id、url、thumb_url、thumb_small_url")
    void fileBrief() {
        assertFields(mapper.valueToTree(image().brief()), "file_id", "url", "thumb_url", "thumb_small_url");
    }

    @Test
    @DisplayName("OperationRecord 字段与 system.md 4.3 一致，action_label 按 database.md 5.17 映射")
    void operationRecord() {
        JsonNode node = mapper.valueToTree(new OperationRecord(
                OffsetDateTime.parse("2026-11-21T14:38:05+08:00"),
                OperatorType.SYSTEM,
                null,
                OperationAction.ORDER_TIMEOUT_CANCEL,
                null));

        assertFields(node, "occurred_at", "operator_type", "operator_name", "action", "action_label", "note");
        assertThat(node.get("action").asString()).isEqualTo("ORDER_TIMEOUT_CANCEL");
        assertThat(node.get("action_label").asString()).isEqualTo("超时未支付取消");
        assertThat(node.get("operator_name").isNull()).isTrue();
        assertThat(node.get("occurred_at").asString()).isEqualTo("2026-11-21T14:38:05+08:00");
    }
}
