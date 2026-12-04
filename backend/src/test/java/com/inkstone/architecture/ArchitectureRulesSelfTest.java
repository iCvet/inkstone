package com.inkstone.architecture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 证明每条规则真的能拦住违规：对 fixture 包中故意违规的类检查，规则必须失败并指出违规类（T-001 DoD）。 */
class ArchitectureRulesSelfTest {

    private static final String FIXTURE_ROOT = "com.inkstone.architecture.fixture";

    private static JavaClasses fixtures;

    @BeforeAll
    static void importFixtures() {
        fixtures = new ClassFileImporter().importPackages(FIXTURE_ROOT);
    }

    @Test
    @DisplayName("下层模块依赖上层模块（cart → trade）被拦截")
    void rejectsReverseModuleDependency() {
        assertViolation(InkstoneArchitectureRules::moduleDependencyDirection, "FixtureCartService");
    }

    @Test
    @DisplayName("controller 直接使用 mapper 或其他模块被拦截")
    void rejectsControllerBypassingService() {
        assertViolation(InkstoneArchitectureRules::entryLayersOnlyCallOwnModule, "FixtureOrderController");
    }

    @Test
    @DisplayName("scheduler 直接使用 mapper 被拦截")
    void rejectsSchedulerUsingMapper() {
        assertViolation(InkstoneArchitectureRules::entryLayersOnlyCallOwnModule, "FixtureJob");
    }

    @Test
    @DisplayName("跨模块使用对方 mapper 被拦截")
    void rejectsForeignMapper() {
        assertViolation(InkstoneArchitectureRules::mappersOnlyUsedByOwnModule, "FixtureCartService");
    }

    @Test
    @DisplayName("domain 依赖 Spring 被拦截")
    void rejectsSpringInDomain() {
        assertViolation(InkstoneArchitectureRules::domainIsFrameworkFree, "FixtureOrder");
    }

    @Test
    @DisplayName("业务代码直接注入 RedisTemplate / RabbitTemplate 被拦截")
    void rejectsDirectRedisAndRabbit() {
        assertViolation(InkstoneArchitectureRules::noDirectRedisOrRabbitTemplate, "FixtureTradeService");
    }

    @Test
    @DisplayName("金额字段用 double 被拦截")
    void rejectsNonBigDecimalMoney() {
        assertViolation(InkstoneArchitectureRules::moneyFieldsAreBigDecimal, "payAmount");
    }

    @Test
    @DisplayName("使用 java.util.Date 被拦截")
    void rejectsJavaUtilDate() {
        assertViolation(InkstoneArchitectureRules::noJavaUtilDate, "FixtureTradeService");
    }

    private static void assertViolation(Function<String, ArchRule> ruleFactory, String offender) {
        ArchRule rule = ruleFactory.apply(FIXTURE_ROOT);
        assertThatThrownBy(() -> rule.check(fixtures))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(offender);
    }
}
