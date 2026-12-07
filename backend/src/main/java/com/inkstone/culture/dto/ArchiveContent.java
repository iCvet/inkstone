package com.inkstone.culture.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.system.dto.FileRef;
import java.util.List;
import java.util.Optional;

/**
 * 档案内容（api/culture.md 4.1 响应形式；字段顺序 = PG-004「文化故事」= PG-114 = PG-211）。请求中的 {@code image_file_ids} 在响应中为
 * {@code images: FileRef[]}。
 *
 * <p>买家端（API-042 {@code culture_story}）只返回 {@code stone_origin} 至 {@code care_note} 与 {@code images}：{@link #forBuyer} 把
 * {@code is_evidence_involved}、{@code references}、{@code is_pledged} 置为 Java {@code null}，序列化时不输出。
 *
 * @param isEvidenceInvolved 含需佐证内容；{@code Optional.empty()} 输出 null（尚未选择），Java null 表示该视图不返回
 * @param references 参考依据（私有图片为带签名地址）；买家端不返回
 * @param isPledged 真实性承诺；买家端不返回
 */
public record ArchiveContent(
        String stoneOrigin,
        String pit,
        List<Pattern> patterns,
        String patternNote,
        String shape,
        String carvingTheme,
        String meaning,
        String authorName,
        String authorIntro,
        String creationStory,
        String craftNote,
        String careNote,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<Boolean> isEvidenceInvolved,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Reference> references,
        List<FileRef> images,
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean isPledged) {

    /**
     * 石品花纹。
     *
     * @param knowledgeEntryId 引用的「石品花纹」知识条目；自行填写时为 null
     * @param name 条目标题快照或自行填写的名称
     */
    public record Pattern(Long knowledgeEntryId, String name) {}

    /**
     * 参考依据（REQ-011 规则 4）。
     *
     * @param images 参考依据图片（用途 {@code REFERENCE_IMAGE}，私有）；请求中为 {@code image_file_ids}
     */
    public record Reference(String content, List<FileRef> images) {}

    /** 买家端形式：去掉承诺、佐证与参考依据。 */
    public ArchiveContent forBuyer() {
        return new ArchiveContent(
                stoneOrigin,
                pit,
                patterns,
                patternNote,
                shape,
                carvingTheme,
                meaning,
                authorName,
                authorIntro,
                creationStory,
                craftNote,
                careNote,
                null,
                null,
                images,
                null);
    }
}
