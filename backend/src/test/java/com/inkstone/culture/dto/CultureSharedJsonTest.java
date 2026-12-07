package com.inkstone.culture.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.culture.domain.ArchiveCheckpoint;
import com.inkstone.culture.domain.ArchiveVersionStatus;
import com.inkstone.culture.domain.KnowledgeCategory;
import com.inkstone.culture.domain.KnowledgeSourceType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 文化内容共享结构（api/culture.md 4.1～4.3）。 */
@JsonTest
class CultureSharedJsonTest {

    private static final String[] BUYER_FIELDS = {
        "stone_origin",
        "pit",
        "patterns",
        "pattern_note",
        "shape",
        "carving_theme",
        "meaning",
        "author_name",
        "author_intro",
        "creation_story",
        "craft_note",
        "care_note",
        "images"
    };

    @Autowired
    private JsonMapper mapper;

    private static ArchiveContent content(Optional<Boolean> isEvidenceInvolved) {
        return new ArchiveContent(
                "端石，产自广东肇庆",
                "麻子坑",
                List.of(new ArchiveContent.Pattern(61L, "鱼脑冻"), new ArchiveContent.Pattern(null, "金线")),
                null,
                "随形",
                "五福捧寿",
                "砚额雕五只蝙蝠环绕寿桃，蝠与「福」谐音，寓意福寿双全",
                "梁砚生",
                null,
                null,
                null,
                null,
                isEvidenceInvolved,
                List.of(new ArchiveContent.Reference("2019 年省工艺美术展金奖证书", List.of())),
                List.of(),
                true);
    }

    @Test
    @DisplayName("商家 / 运营：ArchiveContent 全部字段（请求的 image_file_ids 在响应中为 images）")
    void archiveContentFull() {
        JsonNode node = mapper.valueToTree(content(Optional.of(true)));

        String[] all = new String[BUYER_FIELDS.length + 3];
        System.arraycopy(BUYER_FIELDS, 0, all, 0, BUYER_FIELDS.length);
        all[BUYER_FIELDS.length] = "is_evidence_involved";
        all[BUYER_FIELDS.length + 1] = "references";
        all[BUYER_FIELDS.length + 2] = "is_pledged";
        assertFields(node, all);
        assertFields(node.get("patterns").get(0), "knowledge_entry_id", "name");
        assertThat(node.get("patterns").get(1).get("knowledge_entry_id").isNull())
                .isTrue();
        assertFields(node.get("references").get(0), "content", "images");
    }

    @Test
    @DisplayName("尚未选择是否含需佐证内容时 is_evidence_involved 为 null")
    void evidenceNotChosen() {
        JsonNode node = mapper.valueToTree(content(Optional.empty()));

        assertThat(node.has("is_evidence_involved")).isTrue();
        assertThat(node.get("is_evidence_involved").isNull()).isTrue();
    }

    @Test
    @DisplayName("买家端 culture_story 只返回 stone_origin 至 care_note 与 images")
    void archiveContentBuyer() {
        assertFields(mapper.valueToTree(content(Optional.of(true)).forBuyer()), BUYER_FIELDS);
    }

    @Test
    @DisplayName("ArchiveVersionBrief 字段与 culture.md 4.2 一致")
    void archiveVersionBrief() {
        OffsetDateTime t = OffsetDateTime.parse("2026-11-20T17:05:00+08:00");
        JsonNode node = mapper.valueToTree(new ArchiveVersionBrief(
                3012L,
                2,
                ArchiveVersionStatus.REJECTED,
                false,
                t,
                t,
                "运营管理员（admin）",
                "题材与实物图不符",
                List.of(ArchiveCheckpoint.A_CONSISTENT),
                null,
                null,
                null,
                t,
                t));

        assertFields(
                node,
                "archive_version_id",
                "version_no",
                "status",
                "status_label",
                "is_effective",
                "submitted_at",
                "reviewed_at",
                "reviewer_name",
                "reject_reason",
                "failed_checkpoints",
                "offline_reason",
                "offline_at",
                "voided_at",
                "created_at",
                "updated_at");
        assertThat(node.get("status_label").asString()).isEqualTo("已驳回");
        assertThat(node.get("failed_checkpoints").get(0).asString()).isEqualTo("A_CONSISTENT");
    }

    @Test
    @DisplayName("EntryContent 字段与 culture.md 4.3 一致，出处与 cul_knowledge_source 列同名")
    void entryContent() {
        JsonNode node = mapper.valueToTree(new EntryContent(
                "鱼脑冻",
                KnowledgeCategory.STONE_PATTERN,
                List.of("鱼脑"),
                "鱼脑冻是端砚石品中的上品……",
                List.of(new EntryContent.Source(
                        1, KnowledgeSourceType.BOOK, "端溪砚史", "吴兰修", null, 1834, null, LocalDate.of(2026, 11, 20))),
                List.of()));

        assertFields(node, "title", "category", "aliases", "body", "sources", "images");
        JsonNode source = node.get("sources").get(0);
        assertFields(
                source, "sort_no", "source_type", "title", "author", "publisher", "publish_year", "url", "accessed_on");
        assertThat(source.get("accessed_on").asString()).isEqualTo("2026-11-20");
        assertThat(node.get("category").asString()).isEqualTo("STONE_PATTERN");
    }
}
