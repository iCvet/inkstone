package com.inkstone.catalog.dto;

import com.inkstone.catalog.domain.SourceTargetKind;
import com.inkstone.knowledge.domain.ChunkSourceType;

/**
 * 来源跳转目标（api/catalog.md 3.5）：导购回答来源与历史来源由导购组装，跳转结构与落点由本结构定义。
 *
 * @param displayTitle {@code ARCHIVE} →「[商品文化档案] {商品名称}」；{@code ENTRY} →「[平台知识库] {分类} · {条目标题}」
 * @param sourceVersionId 被引用的版本：档案版本 ID 或条目修订 ID
 */
public record SourceTarget(ChunkSourceType sourceType, String displayTitle, Target target, Long sourceVersionId) {

    /** 商品文化档案前端锚点。 */
    public static final String CULTURE_STORY_ANCHOR = "culture-story";

    /** 跳转目标：{@code ARCHIVE} 落点 PG-004 的文化故事锚点；{@code ENTRY} 落点 PG-045。 */
    public record Target(SourceTargetKind kind, Long productId, String anchor, Long knowledgeEntryId) {}

    /** 商品文化档案来源。 */
    public static SourceTarget archive(String productName, Long productId, Long archiveVersionId) {
        return new SourceTarget(
                ChunkSourceType.ARCHIVE,
                "[商品文化档案] " + productName,
                new Target(SourceTargetKind.PRODUCT_CULTURE_STORY, productId, CULTURE_STORY_ANCHOR, null),
                archiveVersionId);
    }

    /** 平台知识库来源。 */
    public static SourceTarget entry(
            String categoryLabel, String entryTitle, Long knowledgeEntryId, Long knowledgeRevisionId) {
        return new SourceTarget(
                ChunkSourceType.ENTRY,
                "[平台知识库] " + categoryLabel + " · " + entryTitle,
                new Target(SourceTargetKind.KNOWLEDGE_ENTRY, null, null, knowledgeEntryId),
                knowledgeRevisionId);
    }
}
