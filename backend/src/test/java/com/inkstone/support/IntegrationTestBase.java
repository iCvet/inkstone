package com.inkstone.support;

import com.github.dockerjava.api.exception.NotModifiedException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * 集成测试基类（coding-standards 8.1）：Testcontainers 启动 MySQL 8.4、Redis 8、RabbitMQ 4，整个测试 JVM 共用一组容器。
 *
 * <p>{@code -Dinkstone.it.db=local} 时数据库改用本机库（architecture.md 8.2），连接取环境变量
 * {@code INKSTONE_IT_DB_URL}（缺省本机 3306 的 inkstone_test）、{@code INKSTONE_DB_USERNAME}、{@code INKSTONE_DB_PASSWORD}；
 * Redis 与 RabbitMQ 仍用容器。
 *
 * <p>通用 IP 限流（api.md 1.14）对全部 {@code /api/} 请求生效，而 MockMvc 的来源固定为 127.0.0.1、Redis 容器在全部集成测试间共用：
 * 这里把门限放大，避免与被测功能无关的 42901（CR-T-006 问题 3）。只影响后端集成测试，{@code application-test.yml} 与 test 环境
 * 仍为 600；验证限流本身的测试用 {@code @TestPropertySource} 设回 600（优先级高于这里）。
 *
 * <p>截止扫描器不周期自动运行（{@code inkstone.scheduler.deadline-scan.auto-startup=false}，architecture.md 6.6）：缓存的各测试上下文
 * 在整个 Failsafe 运行期间同时存活且共用同一个 MySQL，若都按系统时钟周期扫描，会抢先处理其他测试按测试时钟构造的到期数据。需要同步触发
 * 扫描时直接调用 {@code DeadlineScanner.scanAll()}；需要周期运行的继承 {@link DeadlineScanIntegrationTestBase}。启动完整应用上下文的
 * 集成测试必须继承二者之一，不得另写 {@code @SpringBootTest}。
 *
 * <p>RabbitMQ 的 AMQP 端口固定映射到启动时选定的本机端口，{@link #stopRabbitMq()} / {@link #startRabbitMq()} 停止再启动后端口不变，
 * 已缓存的各测试上下文都能自行恢复连接（「RabbitMQ 停止」的集成测试，coding-standards 8.3-12）。停止期间所有上下文的投递器都连不上，
 * 不会有别的上下文把事件投到别处。
 */
@SpringBootTest(
        properties = {
            "inkstone.rate-limit.general.ip-per-minute=1000000",
            "inkstone.scheduler.deadline-scan.auto-startup=false"
        })
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    private static final String JDBC_PARAMS =
            "connectionTimeZone=Asia/Shanghai&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8";
    /** 对应环境变量 {@code INKSTONE_PUBLIC_BASE_URL}（test / demo 必填）：{@code Origin} 校验允许清单的第一项。 */
    protected static final String PUBLIC_BASE_URL = "https://inkstone-it.example.com";

    /** 对应环境变量 {@code INKSTONE_FILE_ROOT}：集成测试的文件存储根目录，在构建目录内。 */
    protected static final Path FILE_ROOT = Path.of("target", "it-files").toAbsolutePath();

    private static final boolean LOCAL_DB = "local".equals(System.getProperty("inkstone.it.db"));

    private static final MySQLContainer MYSQL;
    private static final GenericContainer<?> REDIS;
    private static final RabbitMQContainer RABBITMQ;

    static {
        if (LOCAL_DB) {
            MYSQL = null;
        } else {
            MYSQL = new MySQLContainer(DockerImageName.parse(ContainerImages.MYSQL))
                    .withDatabaseName("inkstone_test")
                    .withUsername("inkstone")
                    .withPassword("inkstone_it")
                    .withCopyFileToContainer(
                            MountableFile.forHostPath("../deploy/mysql/my.cnf", 0644),
                            "/etc/mysql/conf.d/inkstone.cnf");
            MYSQL.start();
        }
        REDIS = new GenericContainer<>(DockerImageName.parse(ContainerImages.REDIS)).withExposedPorts(6379);
        REDIS.start();
        int amqpPort = freePort();
        RABBITMQ = new RabbitMQContainer(DockerImageName.parse(ContainerImages.RABBITMQ));
        RABBITMQ.setPortBindings(List.of(amqpPort + ":5672"));
        RABBITMQ.start();
    }

    @DynamicPropertySource
    static void connectionProperties(DynamicPropertyRegistry registry) {
        if (LOCAL_DB) {
            registry.add(
                    "spring.datasource.url",
                    () -> env("INKSTONE_IT_DB_URL", "jdbc:mysql://127.0.0.1:3306/inkstone_test?" + JDBC_PARAMS));
            registry.add("spring.datasource.username", () -> env("INKSTONE_DB_USERNAME", "inkstone"));
            registry.add("spring.datasource.password", () -> env("INKSTONE_DB_PASSWORD", ""));
        } else {
            registry.add(
                    "spring.datasource.url",
                    () -> MYSQL.getJdbcUrl() + (MYSQL.getJdbcUrl().contains("?") ? "&" : "?") + JDBC_PARAMS);
            registry.add("spring.datasource.username", MYSQL::getUsername);
            registry.add("spring.datasource.password", MYSQL::getPassword);
        }
        // 缓存的各测试上下文在整个 Failsafe 运行期间同时存活、共用一个 MySQL（max_connections 缺省 151）：连接池按需增长，空闲 10 秒后
        // 收缩到 1 个连接，上下文增多时不会耗尽数据库连接
        registry.add("spring.datasource.hikari.minimum-idle", () -> 1);
        registry.add("spring.datasource.hikari.idle-timeout", () -> 10_000);
        registry.add("INKSTONE_PUBLIC_BASE_URL", () -> PUBLIC_BASE_URL);
        registry.add("INKSTONE_FILE_ROOT", FILE_ROOT::toString);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
        registry.add("spring.rabbitmq.host", RABBITMQ::getHost);
        registry.add("spring.rabbitmq.port", RABBITMQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBITMQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBITMQ::getAdminPassword);
        registry.add("spring.rabbitmq.virtual-host", () -> "/");
    }

    /**
     * 停止 RabbitMQ 容器（数据与端口保留）。停的是全部集成测试共用的容器：<b>要求集成测试串行执行</b>（当前 Failsafe 即如此），并行执行时
     * 其他涉及 RabbitMQ 的集成测试会随机失败；届时改为调用方专用的容器。
     */
    protected static void stopRabbitMq() {
        RABBITMQ.getDockerClient().stopContainerCmd(RABBITMQ.getContainerId()).exec();
    }

    /** 重新启动 {@link #stopRabbitMq()} 停止的 RabbitMQ 容器（已在运行时不做任何事）；返回时 broker 可能尚未就绪。 */
    protected static void startRabbitMq() {
        try {
            RABBITMQ.getDockerClient()
                    .startContainerCmd(RABBITMQ.getContainerId())
                    .exec();
        } catch (NotModifiedException alreadyRunning) {
            // 已在运行
        }
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }
}
