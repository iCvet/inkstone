package com.inkstone.culture.dto;

import com.inkstone.culture.domain.KnowledgeCategory;
import com.inkstone.culture.domain.KnowledgeSourceType;
import com.inkstone.system.dto.FileRef;
import java.time.LocalDate;
import java.util.List;

/**
 * 知识条目内容（api/culture.md 4.3 响应形式）：请求中的 {@code image_file_ids} 在响应中为 {@code images: FileRef[]}。草稿可能缺少
 * 标题、分类、正文（为 null）。
 *
 * @param aliases 别名 / 关键词
 * @param sources 出处，按 {@code sort_no}
 */
public record EntryContent(
        String title,
        KnowledgeCategory category,
        List<String> aliases,
        String body,
        List<Source> sources,
        List<FileRef> images) {

    /**
     * 出处（与 {@code cul_knowledge_source} 列同名）。
     *
     * @param publishYear 4 位年份，未填为 null
     * @param accessedOn 访问日期 {@code YYYY-MM-DD}，未填为 null
     */
    public record Source(
            int sortNo,
            KnowledgeSourceType sourceType,
            String title,
            String author,
            String publisher,
            Integer publishYear,
            String url,
            LocalDate accessedOn) {}
}
