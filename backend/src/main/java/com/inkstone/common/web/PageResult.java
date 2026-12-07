package com.inkstone.common.web;

import java.util.List;

/**
 * 页码分页响应（api.md 1.5）：{@code {items, total, page, page_size}}；{@code page} 为实际页码（越界时为最后一页）。
 * 需要随筛选条件变化的汇总时用 {@link SummarizedPageResult}。
 */
public record PageResult<T>(List<T> items, long total, int page, int pageSize) {

    public PageResult {
        items = List.copyOf(items);
    }

    /** {@code query} 应已经过 {@link PageQuery#clampTo(long)}。 */
    public static <T> PageResult<T> of(List<T> items, long total, PageQuery query) {
        return new PageResult<>(items, total, query.page(), query.pageSize());
    }
}
