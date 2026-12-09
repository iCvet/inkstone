package com.inkstone.scheduler;

import java.time.Duration;

/**
 * 一个到期任务一次运行的结果（批次结果日志；API-404 {@code run_jobs} 汇总 {@code processed} 与耗时）。
 *
 * @param job 任务名
 * @param due 取到的到期 ID 数（去重）
 * @param processed 落库的条数
 * @param skipped 复核未通过而跳过的条数
 * @param failed 处理抛出异常的条数
 * @param duration 运行耗时
 */
public record JobRunResult(String job, int due, int processed, int skipped, int failed, Duration duration) {}
