package com.inkstone.scheduler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 测试用示例到期任务（tasks.md T-008「用一个测试用的示例任务验证框架」）：表 {@code status = 'PENDING' AND deadline_at <= now} 即到期，
 * 处理为 {@code DONE}。按 coding-standards 5-10 的写法：无锁按 {@code (deadline_at, id)} 键集续批取到期对象，逐条独立短事务
 * {@code FOR UPDATE SKIP LOCKED} 复核后条件更新；
 * {@code process_count} 每处理一次 + 1，用于断言「只处理一次」。
 *
 * <p>真实任务的两步在所属模块 service 中（scheduler 不碰 mapper、不开事务）；这里为测试直接用 {@link JdbcTemplate} 与
 * {@link TransactionTemplate}。
 */
final class SampleDeadlineJob implements DeadlineJob {

    private final String table;
    private final String instance;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactionTemplate;
    private final Duration holdLock;

    /**
     * @param table 表名（各测试类各用一张）
     * @param instance 扫描器实例标识，写入 {@code processed_by}
     * @param holdLock 复核加锁后持锁的时长（让并发实例确实遇到被锁定的行），零为不等待
     */
    SampleDeadlineJob(
            String table,
            String instance,
            JdbcTemplate jdbc,
            TransactionTemplate transactionTemplate,
            Duration holdLock) {
        this.table = table;
        this.instance = instance;
        this.jdbc = jdbc;
        this.transactionTemplate = transactionTemplate;
        this.holdLock = holdLock;
    }

    void createTable() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS " + table + " (id BIGINT NOT NULL PRIMARY KEY,"
                + " status VARCHAR(16) NOT NULL, deadline_at DATETIME NOT NULL, processed_by VARCHAR(32) NULL,"
                + " process_count INT NOT NULL DEFAULT 0, KEY idx_" + table
                + "_status_deadline (status, deadline_at))");
    }

    void dropTable() {
        jdbc.execute("DROP TABLE IF EXISTS " + table);
    }

    void deleteAll() {
        jdbc.update("DELETE FROM " + table);
    }

    void insert(long id, LocalDateTime deadline) {
        jdbc.update("INSERT INTO " + table + " (id, status, deadline_at) VALUES (?, 'PENDING', ?)", id, deadline);
    }

    String status(long id) {
        return jdbc.queryForObject("SELECT status FROM " + table + " WHERE id = ?", String.class, id);
    }

    /** 每行被处理的次数：ID → 次数。 */
    Map<Long, Integer> processCounts() {
        Map<Long, Integer> counts = new TreeMap<>();
        jdbc.query("SELECT id, process_count FROM " + table, rs -> {
            counts.put(rs.getLong(1), rs.getInt(2));
        });
        return counts;
    }

    /** 由指定实例处理的行数。 */
    int processedBy(String processedBy) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE processed_by = ?", Integer.class, processedBy);
        return count == null ? 0 : count;
    }

    @Override
    public String name() {
        return "SAMPLE";
    }

    @Override
    public List<DueItem> findDue(LocalDateTime now, DueItem after, int limit) {
        RowMapper<DueItem> mapper = (rs, row) -> new DueItem(rs.getLong(1), rs.getObject(2, LocalDateTime.class));
        String select =
                "SELECT id, deadline_at AS sort_at FROM " + table + " WHERE status = 'PENDING' AND deadline_at <= ?";
        String order = " ORDER BY deadline_at, id LIMIT ?";
        if (after == null) {
            return jdbc.query(select + order, mapper, now, limit);
        }
        return jdbc.query(
                select + " AND (deadline_at > ? OR (deadline_at = ? AND id > ?))" + order,
                mapper,
                now,
                after.sortAt(),
                after.sortAt(),
                after.id(),
                limit);
    }

    @Override
    public Outcome process(long id, LocalDateTime now) {
        return transactionTemplate.execute(status -> {
            List<Long> locked = jdbc.queryForList(
                    "SELECT id FROM " + table + " WHERE id = ? AND status = 'PENDING' AND deadline_at <= ?"
                            + " FOR UPDATE SKIP LOCKED",
                    Long.class,
                    id,
                    now);
            if (locked.isEmpty()) {
                return Outcome.SKIPPED;
            }
            if (!holdLock.isZero()) {
                jdbc.execute("DO SLEEP(" + holdLock.toMillis() / 1000.0 + ")");
            }
            jdbc.update(
                    "UPDATE " + table + " SET status = 'DONE', processed_by = ?, process_count = process_count + 1"
                            + " WHERE id = ? AND status = 'PENDING'",
                    instance,
                    id);
            return Outcome.PROCESSED;
        });
    }
}
