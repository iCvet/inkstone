package com.inkstone.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.inkstone.support.DeadlineScanIntegrationTestBase;
import com.inkstone.support.IntegrationTestBase;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 完整上下文集成测试必须继承 {@link IntegrationTestBase} 体系（coding-standards V1.10 8.1、architecture.md V1.10 6.6，CR-T-008 第 2 轮
 * 问题 10）：另写 {@code @SpringBootTest} 自建的上下文保持截止扫描开关缺省 {@code true}，会按系统时钟周期扫描、抢先处理其他测试的数据。
 *
 * <p>只导入测试类（{@link ImportOption.OnlyIncludeTests}），与检查生产代码的 {@link ArchitectureArchTest} 分开。被 {@code @SpringBootTest}
 * 标注的类——直接标注、经元注解（自定义组合注解）标注、或经继承得到（{@code @SpringBootTest} 是 {@code @Inherited}，沿父类链检查）——
 * 必须 {@code isAssignableTo(IntegrationTestBase.class)}。{@code @WebMvcTest} 等切片测试不以 {@code @SpringBootTest} 为元注解，不命中。
 * {@code architecture/fixture} 下的样例不参与本检查，由 {@link IntegrationTestBaseArchRuleSelfTest} 单独导入自检。
 */
@AnalyzeClasses(packages = "com.inkstone", importOptions = ImportOption.OnlyIncludeTests.class)
class IntegrationTestBaseArchTest {

    static final String FIXTURE_PACKAGE = "com.inkstone.architecture.fixture..";

    private static final DescribedPredicate<JavaClass> ANNOTATED_WITH_SPRING_BOOT_TEST = DescribedPredicate.describe(
            "are annotated with @SpringBootTest (directly, meta-annotated or inherited)",
            IntegrationTestBaseArchTest::hasSpringBootTest);

    private static final ArchCondition<JavaClass> EXTEND_INTEGRATION_TEST_BASE =
            new ArchCondition<>("extend IntegrationTestBase or DeadlineScanIntegrationTestBase") {
                @Override
                public void check(JavaClass javaClass, ConditionEvents events) {
                    String message = javaClass.getName() + " 带 @SpringBootTest 但未继承 IntegrationTestBase：改为继承 "
                            + IntegrationTestBase.class.getSimpleName() + " 或 "
                            + DeadlineScanIntegrationTestBase.class.getSimpleName()
                            + "，不得另写 @SpringBootTest 自建上下文（coding-standards 8.1）";
                    events.add(new SimpleConditionEvent(
                            javaClass, javaClass.isAssignableTo(IntegrationTestBase.class), message));
                }
            };

    @ArchTest
    static final ArchRule fullContextTestsExtendIntegrationTestBase =
            fullContextTestsExtendIntegrationTestBase(FIXTURE_PACKAGE);

    /** @param excludedPackages 不参与检查的包（正式检查排除夹具；自检不排除） */
    static ArchRule fullContextTestsExtendIntegrationTestBase(String... excludedPackages) {
        return classes()
                .that(ANNOTATED_WITH_SPRING_BOOT_TEST)
                .and()
                .resideOutsideOfPackages(excludedPackages)
                .should(EXTEND_INTEGRATION_TEST_BASE);
    }

    /** 自身或任一父类直接标注、或经元注解标注了 {@code @SpringBootTest}。 */
    static boolean hasSpringBootTest(JavaClass javaClass) {
        return javaClass.getClassHierarchy().stream()
                .anyMatch(type ->
                        type.isAnnotatedWith(SpringBootTest.class) || type.isMetaAnnotatedWith(SpringBootTest.class));
    }
}
