package com.inkstone.common.web;

/**
 * 分页入参（api.md 1.5、coding-standards 6-7）：{@code page} 从 1 开始，{@code page_size} 缺省值由接口决定，上限 50。
 *
 * <p>参数格式错误（非正整数、超过上限）由 controller 的 Bean Validation 给出 40001；本类只做缺省值与越界页处理。
 */
public record PageQuery(int page, int pageSize) {

    public static final int MAX_PAGE_SIZE = 50;
    public static final int DEFAULT_PAGE_SIZE = 20;

    public PageQuery {
        if (page < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page 从 1 开始，page_size 为 1–" + MAX_PAGE_SIZE);
        }
    }

    /** 由请求参数构造：未传 page 取 1，未传 page_size 取该接口的缺省值（ux-spec 6.3）。 */
    public static PageQuery of(Integer page, Integer pageSize, int defaultPageSize) {
        return new PageQuery(page == null ? 1 : page, pageSize == null ? defaultPageSize : pageSize);
    }

    /** 页码超出范围时返回最后一页；{@code total = 0} 时为第 1 页（api.md 1.5）。 */
    public PageQuery clampTo(long total) {
        long lastPage = Math.max(1, (total + pageSize - 1) / pageSize);
        return page <= lastPage ? this : new PageQuery((int) lastPage, pageSize);
    }

    /** 当前页第一条的偏移量（SQL OFFSET）。 */
    public long offset() {
        return (long) (page - 1) * pageSize;
    }
}
