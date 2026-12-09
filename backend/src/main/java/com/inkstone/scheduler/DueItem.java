package com.inkstone.scheduler;

import java.time.LocalDateTime;

/**
 * 一条到期对象的键集位置（coding-standards 5-10 ①）：取 ID 按 {@code (sortAt, id)} 升序，续批从上一批末行之后取。
 *
 * @param id 对象 ID
 * @param sortAt 排序时刻（截止列的值）；没有合适时间列、只按 ID 排序的任务为 {@code null}
 */
public record DueItem(long id, LocalDateTime sortAt) {}
