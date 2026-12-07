package com.inkstone.common.web;

import java.util.List;

/**
 * 带汇总的页码分页响应（api.md 1.5，如结算台账）：{@code summary} 与 {@code items} 使用同一筛选条件（NFR-015），结构由分册定义。
 */
public record SummarizedPageResult<T, S>(List<T> items, long total, int page, int pageSize, S summary) {

    public SummarizedPageResult {
        items = List.copyOf(items);
    }

    /** {@code query} 应已经过 {@link PageQuery#clampTo(long)}。 */
    public static <T, S> SummarizedPageResult<T, S> of(List<T> items, long total, PageQuery query, S summary) {
        return new SummarizedPageResult<>(items, total, query.page(), query.pageSize(), summary);
    }
}
