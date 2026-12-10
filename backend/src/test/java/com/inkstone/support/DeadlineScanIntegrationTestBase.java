package com.inkstone.support;

import com.inkstone.scheduler.DeadlineScanner;
import com.inkstone.scheduler.JobRunResult;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

/**
 * 截止时刻扫描的集成测试模板（tasks.md T-008 DoD、coding-standards 8.3-8，供各到期任务复用）：上下文注入 {@link MutableClock}
 * （{@code @Primary}，应用内一切「当前时刻」都取它），真实的 {@link DeadlineScanner} 按 5 秒周期运行全部已注册任务。
 *
 * <p><b>开关口径</b>（architecture.md 6.6）：{@link IntegrationTestBase} 关闭截止扫描的周期自动运行（{@code
 * inkstone.scheduler.deadline-scan.auto-startup=false}），本类用 {@link TestPropertySource} 设回 {@code true}。每个测试类一个上下文、
 * 类结束即关闭（{@link DirtiesContext}），本类的扫描器与时钟不会在后续测试类运行期间处理共用数据库中的数据；其他缓存上下文不周期扫描，
 * 也不会抢先处理本类按测试时钟构造的到期数据。
 *
 * <p><b>典型写法</b>（NFR-018「截止时刻之前未发生、截止时刻 + 30 秒之后已发生」）：
 *
 * <pre>{@code
 * 构造截止时刻为 deadline 的业务数据;
 * clock.setTo(deadline 前 1 秒);
 * scanNow();                                  // 同步运行一次全部任务
 * 断言尚未处理;
 * clock.advance(Duration.ofSeconds(1));       // 推进到截止时刻
 * awaitProcessedWithinWindow("…", () -> 已处理); // 由 5 秒周期的扫描器在 30 秒内完成
 * }</pre>
 *
 * <p><b>到期任务的 {@code findDue} 实现要求</b>（coding-standards 5-10 ①）：按 {@code ORDER BY 截止列, id} 键集续批，续批条件写展开的
 * {@code OR}（{@code 截止列 > after.sortAt OR (截止列 = after.sortAt AND id > after.id)}）。每个到期任务的集成测试须覆盖「同一截止时刻
 * 多条、跨批边界」不重不漏：构造 101 条截止时刻相同的到期数据，推进时钟后 {@code scanNow()} 一次，断言 101 条全部处理且每条只处理一次
 * （写法见 {@code scheduler/DeadlineScannerManualRunIT}）。
 *
 * <p><b>注意</b>：{@code @Primary} 时钟作用于上下文内一切取 {@code Clock} 的组件，包括事务外发表投递器的租约与失败退避
 * （{@code OutboxEventStore} 的 {@code next_attempt_at}）和业务编号。时钟冻结或不推进时，首次投递失败的事件不会重试、租约不会过期；断言
 * 事件已投递前如有失败重试，需推进时钟。
 */
@Import(DeadlineScanIntegrationTestBase.MutableClockConfig.class)
@TestPropertySource(properties = DeadlineScanner.AUTO_STARTUP_PROPERTY + "=true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class DeadlineScanIntegrationTestBase extends IntegrationTestBase {

    /** NFR-018：截止时刻之后 ≤ 30 秒内完成自动处理（按真实时间等待，扫描周期本身不随测试时钟变化）。 */
    protected static final Duration NFR_018_WINDOW = Duration.ofSeconds(30);

    /** 上下文启动时的时钟读数（北京时间）；测试按需 {@link MutableClock#setTo} / {@link MutableClock#advance}。 */
    protected static final String CLOCK_START = "2026-11-21T14:35:12";

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected DeadlineScanner scanner;

    /** 同步运行一次全部截止扫描任务（与周期运行串行，返回时本次运行已完成），用于断言「截止前未处理」或立即处理。 */
    protected List<JobRunResult> scanNow() {
        return scanner.scanAll();
    }

    /** 等待周期运行的扫描器完成处理，最长 {@link #NFR_018_WINDOW}；从推进时钟之后调用。 */
    protected void awaitProcessedWithinWindow(String description, BooleanSupplier processed) {
        Poll.until(NFR_018_WINDOW, description, processed);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MutableClockConfig {

        @Bean
        @Primary
        MutableClock mutableClock() {
            return MutableClock.at(CLOCK_START);
        }
    }
}
