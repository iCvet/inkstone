package com.inkstone.common.web;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;

/**
 * 分页入参（api.md 1.5、coding-standards 6-7）：{@code page} 从 1 开始，{@code page_size} 缺省值由接口决定，上限 50。
 *
 * <p>参数格式错误（非正整数、超过上限）应由 controller 的 Bean Validation 给出 40001；{@link #of} 再兜底校验一次，
 * 漏写校验时同样得到 40001（字段错误码 {@code INVALID}），而不是 50000。规范构造器只做内部断言。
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
        int resolvedPage = page == null ? 1 : page;
        int resolvedPageSize = pageSize == null ? defaultPageSize : pageSize;
        if (resolvedPage < 1) {
            throw BizException.invalidField("page", FieldErrorItem.INVALID, "页码从 1 开始");
        }
        if (resolvedPageSize < 1 || resolvedPageSize > MAX_PAGE_SIZE) {
            throw BizException.invalidField("page_size", FieldErrorItem.INVALID, "每页条数为 1–" + MAX_PAGE_SIZE);
        }
        return new PageQuery(resolvedPage, resolvedPageSize);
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
