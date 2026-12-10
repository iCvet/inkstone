package com.inkstone.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.architecture.fixture.itbase.InheritedSelfBuiltContextFixture;
import com.inkstone.architecture.fixture.itbase.InheritingBaseFixture;
import com.inkstone.architecture.fixture.itbase.InheritingScanBaseFixture;
import com.inkstone.architecture.fixture.itbase.MetaAnnotatedContextFixture;
import com.inkstone.architecture.fixture.itbase.SelfBuiltContextFixture;
import com.inkstone.architecture.fixture.itbase.SliceTestFixture;
import com.inkstone.support.IntegrationTestBase;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link IntegrationTestBaseArchTest} 的规则自检（coding-standards V1.10 8.1）：违规夹具单独导入后被拦截，合规夹具与切片测试不误报。 */
class IntegrationTestBaseArchRuleSelfTest {

    private final ArchRule rule = IntegrationTestBaseArchTest.fullContextTestsExtendIntegrationTestBase();

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            classes = {
                SelfBuiltContextFixture.class,
                MetaAnnotatedContextFixture.class,
                InheritedSelfBuiltContextFixture.class
            })
    @DisplayName("coding-standards 8.1 另写 @SpringBootTest（直接、经元注解、经继承）的类被拦截，信息含类名与改法")
    void selfBuiltContextIsRejected(Class<?> violator) {
        EvaluationResult result = rule.evaluate(new ClassFileImporter().importClasses(violator));

        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().getDetails())
                .singleElement()
                .asString()
                .contains(violator.getName())
                .contains("改为继承 IntegrationTestBase 或 DeadlineScanIntegrationTestBase");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(classes = {InheritingBaseFixture.class, InheritingScanBaseFixture.class, SliceTestFixture.class})
    @DisplayName(
            "coding-standards 8.1 继承 IntegrationTestBase / DeadlineScanIntegrationTestBase 的类与 @WebMvcTest 切片测试不被拦截")
    void compliantClassesPass(Class<?> compliant) {
        JavaClasses classes = new ClassFileImporter().importClasses(compliant);

        assertThat(rule.evaluate(classes).hasViolation()).isFalse();
    }

    @Test
    @DisplayName("coding-standards 8.1 正式检查排除 architecture.fixture 包：违规夹具不使全量检查失败")
    void fixturePackageIsExcludedFromTheRealCheck() {
        JavaClasses classes = new ClassFileImporter().importClasses(SelfBuiltContextFixture.class);

        assertThat(IntegrationTestBaseArchTest.fullContextTestsExtendIntegrationTestBase
                        .evaluate(classes)
                        .hasViolation())
                .isFalse();
    }

    @Test
    @DisplayName("coding-standards 8.1 只导入测试类时规则确有作用对象：基类、现有集成测试被选中且全部通过，切片测试不被选中")
    void realTestClassesAreSelectedAndPass() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.OnlyIncludeTests())
                .importPackages("com.inkstone");

        assertThat(classes.stream().filter(IntegrationTestBaseArchTest::hasSpringBootTest))
                .extracting(JavaClass::getName)
                .contains(IntegrationTestBase.class.getName(), "com.inkstone.scheduler.DeadlineScannerManualRunIT")
                .doesNotContain("com.inkstone.common.redis.IdempotencyKeyWebMvcTest");
        assertThat(IntegrationTestBaseArchTest.fullContextTestsExtendIntegrationTestBase
                        .evaluate(classes)
                        .hasViolation())
                .isFalse();
    }
}
