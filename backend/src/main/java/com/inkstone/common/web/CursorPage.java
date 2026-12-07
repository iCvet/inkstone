package com.inkstone.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * 游标分页响应（api.md 1.5，消息流）：{@code items} 按消息 ID 正序，不返回 total；向前翻页返回 {@code has_more_before}，
 * 重连补拉返回 {@code has_more_after}，二者只出现一个。
 */
public record CursorPage<T>(
        List<T> items,
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean hasMoreBefore,
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean hasMoreAfter) {

    public static final int DEFAULT_LIMIT = 50;
    public static final int MAX_LIMIT = 100;

    public CursorPage {
        items = List.copyOf(items);
    }

    /** 按 {@code before_message_id} 取更早的消息。 */
    public static <T> CursorPage<T> before(List<T> items, boolean hasMoreBefore) {
        return new CursorPage<>(items, hasMoreBefore, null);
    }

    /** 按 {@code after_message_id} 补拉更新的消息。 */
    public static <T> CursorPage<T> after(List<T> items, boolean hasMoreAfter) {
        return new CursorPage<>(items, null, hasMoreAfter);
    }
}
