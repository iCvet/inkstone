package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.event.EventQueuePurger;
import com.inkstone.common.event.OutboxRelay;
import com.inkstone.common.redis.RedisEnvKeyCleaner;
import com.inkstone.common.time.BeijingTime;
import com.inkstone.common.web.TestDataResetGate;
import com.inkstone.system.domain.ResetDataset;
import com.inkstone.system.dto.ResetTestDataResponse;
import com.inkstone.system.port.TestDataResetListener;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;

/**
 * 测试辅助：重置为种子数据（API-397，仅 test profile；步骤见 api/system.md API-397、database.md 8.1）。重置期间由
 * {@link TestDataResetGate} 拒绝其他请求（50301），同一时刻只允许一次重置。
 *
 * <ol>
 *   <li>前置校验与暂停：(a) {@code SELECT DATABASE()} 必须为 {@value #TEST_DATABASE}；(b) 等待已通过闸门的在途请求结束；(c) 暂停
 *       事务外发表投递器与各监听方的后台处理（截止扫描器等），等待进行中的批次结束。(b)、(c) 各最长 10 秒，超时即本步失败；本步失败时库与
 *       缓存都未改动；
 *   <li>对当前库全部表（不含 {@code flyway_schema_history}）执行 {@code TRUNCATE}——测试库专用，含禁删表；
 *   <li>执行 {@code db/seed/base} 种子，{@code DEMO} 时再执行 {@code db/seed/demo}（与部署同一套脚本，任何违反约束的行都使本步失败）；
 *   <li>删除本环境 Redis 键 {@code ink:test:*}；
 *   <li>清除进程内状态：参数覆盖（API-398）与参数缓存，以及各监听方的状态与缓存；
 *   <li>清空本虚拟主机的事件队列与死信队列；
 *   <li>恢复第 1 步暂停的后台处理（失败时同样恢复）。
 * </ol>
 *
 * <p>任一步失败即中止，返回 50000，{@code data.failed_step} 为「步骤号: 错误摘要」，并记 ERROR（带堆栈）。{@code clock_at}、test 夹具
 * 与 {@code DEMO} 的演示图片摘要回填（第 3a、6a 步）由 T-131 实现。
 */
@Service
@Profile("test")
public class TestDataResetService {

    static final String FLYWAY_HISTORY_TABLE = "flyway_schema_history";

    /** 测试环境约定库名（api/system.md API-397 第 1 步 (a)、architecture.md 6.5 {@code INKSTONE_DB_NAME}）。 */
    static final String TEST_DATABASE = "inkstone_test";

    /** 第 1 步 (b)、(c) 的最长等待时间。 */
    static final Duration PAUSE_TIMEOUT = Duration.ofSeconds(10);

    static final int FAILURE_SUMMARY_MAX_LENGTH = 200;

    private static final Logger log = LoggerFactory.getLogger(TestDataResetService.class);

    private final TestDataResetGate gate;
    private final DataSource dataSource;
    private final OutboxRelay outboxRelay;
    private final RedisEnvKeyCleaner redisCleaner;
    private final EventQueuePurger queuePurger;
    private final ParamService paramService;
    private final TechParamService techParamService;
    private final List<TestDataResetListener> listeners;
    private final Clock clock;
    private final ResourcePatternResolver resources = new PathMatchingResourcePatternResolver();

    public TestDataResetService(
            TestDataResetGate gate,
            DataSource dataSource,
            OutboxRelay outboxRelay,
            RedisEnvKeyCleaner redisCleaner,
            EventQueuePurger queuePurger,
            ParamService paramService,
            TechParamService techParamService,
            List<TestDataResetListener> listeners,
            Clock clock) {
        this.gate = gate;
        this.dataSource = dataSource;
        this.outboxRelay = outboxRelay;
        this.redisCleaner = redisCleaner;
        this.queuePurger = queuePurger;
        this.paramService = paramService;
        this.techParamService = techParamService;
        this.listeners = List.copyOf(listeners);
        this.clock = clock;
    }

    /**
     * @throws BizException 50301：已有重置在进行；50000（{@code failed_step}）：某一步失败
     */
    public ResetTestDataResponse reset(ResetDataset dataset) {
        if (!gate.tryEnter()) {
            throw BizException.of(ErrorCode.SERVICE_UNAVAILABLE);
        }
        long start = System.nanoTime();
        boolean relayWasRunning = outboxRelay.isRunning();
        BizException failure = null;
        try {
            try {
                step("1", this::checkAndPause);
                step("2", this::truncateAllTables);
                step("3", () -> runSeeds(dataset));
                step("4", redisCleaner::deleteAll);
                step("5", () -> {
                    techParamService.clearOverrides();
                    paramService.evictCache();
                    listeners.forEach(TestDataResetListener::onDataReset);
                });
                step("6", queuePurger::purgeAll);
            } catch (BizException e) {
                failure = e;
            }
            try {
                step("7", () -> resume(relayWasRunning));
            } catch (BizException e) {
                failure = failure == null ? e : failure;
            }
        } finally {
            gate.exit();
        }
        if (failure != null) {
            throw failure;
        }
        long durationMs = (System.nanoTime() - start) / 1_000_000;
        log.info("test data reset to {} in {} ms", dataset, durationMs);
        return new ResetTestDataResponse(
                dataset.code(),
                List.of(),
                OffsetDateTime.now(clock),
                OffsetDateTime.now(BeijingTime.systemClock()),
                durationMs);
    }

    private void checkAndPause() {
        String database = currentDatabase();
        if (!TEST_DATABASE.equals(database)) {
            throw new IllegalStateException("database is '" + database + "', expected '" + TEST_DATABASE + "'");
        }
        try {
            if (!gate.awaitIdle(PAUSE_TIMEOUT)) {
                throw new IllegalStateException(
                        "in-flight requests did not finish within " + PAUSE_TIMEOUT.toSeconds() + "s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for in-flight requests", e);
        }
        if (!outboxRelay.stopAndAwait(PAUSE_TIMEOUT)) {
            throw new IllegalStateException(
                    "outbox relay: running batch did not finish within " + PAUSE_TIMEOUT.toSeconds() + "s");
        }
        listeners.forEach(TestDataResetListener::pauseForReset);
    }

    private String currentDatabase() {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery("SELECT DATABASE()")) {
            return rs.next() ? rs.getString(1) : null;
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    private void resume(boolean relayWasRunning) {
        RuntimeException failure = null;
        for (TestDataResetListener listener : listeners) {
            try {
                listener.resumeAfterReset();
            } catch (RuntimeException e) {
                failure = failure == null ? e : failure;
            }
        }
        if (relayWasRunning) {
            outboxRelay.start();
        }
        if (failure != null) {
            throw failure;
        }
    }

    private void truncateAllTables() {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try (Statement statement = connection.createStatement()) {
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery("SELECT table_name FROM information_schema.tables"
                    + " WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            tables.remove(FLYWAY_HISTORY_TABLE);
            for (String table : tables) {
                statement.execute("TRUNCATE TABLE `" + table + "`");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    private void runSeeds(ResetDataset dataset) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding("UTF-8");
        populator.addScripts(seedScripts("base"));
        if (dataset == ResetDataset.DEMO) {
            populator.addScripts(seedScripts("demo"));
        }
        populator.execute(dataSource);
    }

    /** {@code db/seed/<层>/R__*.sql}，按文件名顺序（与 Flyway 可重复迁移的执行顺序一致）。 */
    private Resource[] seedScripts(String layer) {
        try {
            Resource[] scripts = resources.getResources("classpath:db/seed/" + layer + "/R__*.sql");
            Arrays.sort(scripts, Comparator.comparing(Resource::getFilename));
            if (scripts.length == 0) {
                throw new IllegalStateException("no seed scripts in db/seed/" + layer);
            }
            return scripts;
        } catch (IOException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static void step(String step, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.error("test data reset failed at step {}", step, e);
            throw BizException.of(ErrorCode.SYSTEM_ERROR).with("failed_step", step + ": " + summary(e));
        }
    }

    /** 「异常类型: 最内层原因的消息」（如 JDBC 包装异常取驱动给出的原因），截断到 {@value #FAILURE_SUMMARY_MAX_LENGTH} 字符。 */
    static String summary(Throwable e) {
        String message = NestedExceptionUtils.getMostSpecificCause(e).getMessage();
        String text = e.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        return text.length() <= FAILURE_SUMMARY_MAX_LENGTH ? text : text.substring(0, FAILURE_SUMMARY_MAX_LENGTH);
    }
}
