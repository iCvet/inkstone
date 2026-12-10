package com.inkstone.system.port;

/**
 * 测试数据重置（API-397，仅 test profile）的监听端口：持有后台处理或进程内状态的上层模块实现本接口（{@code @Profile("test")} 的 Bean），
 * 由 system 的重置流程按步骤同步调用（api/system.md API-397 重置步骤）。默认方法什么也不做，实现方只覆盖需要的步骤。
 *
 * <ul>
 *   <li>截止扫描器（scheduler）：第 1 步暂停、第 7 步恢复；
 *   <li>第 5 步「清除进程内状态」：导购故障与限流覆盖（API-399 / 400）、模拟支付与物流开关（API-402 / 403）、时钟（API-404）、模拟短信开关
 *       （API-405）、通用限流覆盖（API-406）各由所属任务实现；知识库可见快照与知识片段重建（database.md 8.1 ⑥，T-048）；种子账号密码哈希
 *       （database.md 8.1 ③，按 {@code INKSTONE_BOOTSTRAP_*} 写入，由账号模块实现）。
 * </ul>
 *
 * <p>任一方法抛出异常即视为所在步骤失败，重置中止并返回 50000（{@code failed_step}）。
 */
public interface TestDataResetListener {

    /** 第 1 步：暂停本实例的后台处理，返回前等待进行中的批次结束。 */
    default void pauseForReset() {}

    /** 第 5 步：数据库与 Redis 已恢复为种子状态之后，清除进程内状态、重建缓存。 */
    default void onDataReset() {}

    /** 第 7 步：恢复第 1 步暂停的后台处理（重置失败时也会调用）。 */
    default void resumeAfterReset() {}
}
