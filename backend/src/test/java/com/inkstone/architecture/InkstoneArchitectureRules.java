package com.inkstone.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.inkstone.common.money.MoneyInput;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.data.redis.core.RedisOperations;

/**
 * 分层与模块依赖规则（architecture.md 3.2、coding-standards 3.1）。规则以根包为参数，
 * 生产代码用 {@code com.inkstone} 检查，自检用故意违规的夹具包检查。
 */
final class InkstoneArchitectureRules {

    /** 模块依赖方向：从上到下，只允许左（上）调用右（下）。 */
    static final List<String> BUSINESS_MODULES = List.of(
            "guide",
            "cs",
            "supervise",
            "settlement",
            "aftersale",
            "fulfillment",
            "payment",
            "trade",
            "cart",
            "catalog",
            "knowledge",
            "culture",
            "product",
            "shop",
            "account",
            "message",
            "system");

    static final List<String> BASE_MODULES = List.of("integration", "common");

    static final String SCHEDULER = "scheduler";

    private InkstoneArchitectureRules() {}

    /** 只允许上层模块依赖下层模块，禁止反向与环；scheduler 在最上层，任何模块都不得依赖它。 */
    static ArchRule moduleDependencyDirection(String root) {
        List<String> order = new ArrayList<>(BUSINESS_MODULES);
        order.addAll(BASE_MODULES);
        List<ArchRule> rules = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            List<String> upper = new ArrayList<>();
            upper.add(pkg(root, SCHEDULER));
            for (int j = 0; j < i; j++) {
                upper.add(pkg(root, order.get(j)));
            }
            rules.add(noClasses()
                    .that()
                    .resideInAPackage(pkg(root, order.get(i)))
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(upper.toArray(String[]::new))
                    .as("模块 " + order.get(i) + " 不得依赖上层模块"));
        }
        return CompositeArchRule.of(rules).as("模块依赖方向（architecture.md 3.2）");
    }

    /** 入口层（controller / consumer / realtime）只调本模块 service：不碰任何 mapper、integration 与其他业务模块。 */
    static ArchRule entryLayersOnlyCallOwnModule(String root) {
        List<ArchRule> rules = new ArrayList<>();
        for (String module : BUSINESS_MODULES) {
            List<String> forbidden = new ArrayList<>();
            forbidden.add(root + ".*.mapper..");
            forbidden.add(pkg(root, "integration"));
            forbidden.add(pkg(root, SCHEDULER));
            BUSINESS_MODULES.stream()
                    .filter(other -> !other.equals(module))
                    .forEach(other -> forbidden.add(pkg(root, other)));
            rules.add(noClasses()
                    .that()
                    .resideInAnyPackage(
                            root + "." + module + ".controller..",
                            root + "." + module + ".consumer..",
                            root + "." + module + ".realtime..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(forbidden.toArray(String[]::new))
                    .as(module + " 的 controller / consumer / realtime 只调本模块 service"));
        }
        rules.add(noClasses()
                .that()
                .resideInAPackage(pkg(root, SCHEDULER))
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(root + ".*.mapper..", pkg(root, "integration"), root + ".*.controller..")
                .as("scheduler 只调各模块 service"));
        return CompositeArchRule.of(rules).as("入口层只调 service（coding-standards 3.1）");
    }

    /** 跨模块只能调用对方的 service，不能使用对方的 mapper。 */
    static ArchRule mappersOnlyUsedByOwnModule(String root) {
        List<ArchRule> rules = new ArrayList<>();
        for (String module : BUSINESS_MODULES) {
            rules.add(noClasses()
                    .that()
                    .resideOutsideOfPackage(pkg(root, module))
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(root + "." + module + ".mapper..")
                    .as(module + " 的 mapper 只由本模块使用"));
        }
        return CompositeArchRule.of(rules).as("mapper 不跨模块使用（architecture.md 3.2 规则 2）");
    }

    /** domain 不依赖 Spring、mapper 与 integration。 */
    static ArchRule domainIsFrameworkFree(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + ".*.domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", root + ".*.mapper..", pkg(root, "integration"))
                .as("domain 不依赖 Spring、mapper、integration（architecture.md 3.2 规则 3）");
    }

    /** Redis / RabbitMQ 只经 common/redis 与 common/event 使用。 */
    static ArchRule noDirectRedisOrRabbitTemplate(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + "..")
                .and()
                .resideOutsideOfPackage(pkg(root, "common"))
                .should()
                .dependOnClassesThat()
                .areAssignableTo(RedisOperations.class)
                .orShould()
                .dependOnClassesThat()
                .areAssignableTo(AmqpTemplate.class)
                .as("业务代码不直接使用 RedisTemplate / RabbitTemplate（architecture.md 3.2 规则 5）");
    }

    /** 金额字段（*Amount、*Price）必须是 BigDecimal（ADR-012）。 */
    static ArchRule moneyFieldsAreBigDecimal(String root) {
        return fields().that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .haveNameMatching("(amount|price|.*Amount|.*Price)")
                .should()
                .haveRawType(BigDecimal.class)
                .as("金额字段必须是 BigDecimal（ADR-012、coding-standards 7.1）");
    }

    /** 请求 DTO 的金额（BigDecimal）必须标注 @MoneyInput，只接受 JSON 字符串（coding-standards 6-8 建议规则）。 */
    static ArchRule requestMoneyFieldsUseMoneyInput(String root) {
        return fields().that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + ".*.dto..")
                .and()
                .areDeclaredInClassesThat()
                .haveSimpleNameEndingWith("Request")
                .and()
                .haveRawType(BigDecimal.class)
                .should()
                .beAnnotatedWith(MoneyInput.class)
                .allowEmptyShould(true)
                .as("请求 DTO 的 BigDecimal 金额字段必须标注 @MoneyInput（coding-standards 6-8、api.md 1.7）");
    }

    /** 时间只用 java.time，禁止 java.util.Date（含其子类）。 */
    static ArchRule noJavaUtilDate(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + "..")
                .should()
                .dependOnClassesThat()
                .areAssignableTo(Date.class)
                .as("禁止使用 java.util.Date（coding-standards 第 9 节）");
    }

    private static String pkg(String root, String module) {
        return root + "." + module + "..";
    }
}
