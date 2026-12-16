package com.inkstone.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.web.ViewShaped;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaConstructorCall;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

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

    /**
     * 6-8 规则 (b)：请求 DTO（{@code ..dto..} 中以 Request 结尾的类及其嵌套类）的 BigDecimal 字段必须标注 @MoneyInput，只接受 JSON 字符串。
     */
    static ArchRule requestMoneyFieldsUseMoneyInput(String root) {
        return fields().that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + ".*.dto..")
                .and()
                .areDeclaredInClassesThat(REQUEST_OR_NESTED_IN_REQUEST)
                .and()
                .haveRawType(BigDecimal.class)
                .should()
                .beAnnotatedWith(MoneyInput.class)
                .allowEmptyShould(true)
                .as("请求 DTO（含嵌套类）的 BigDecimal 金额字段必须标注 @MoneyInput（coding-standards 6-8 (b)、api.md 1.7）");
    }

    /**
     * 6-8 规则 (c)：controller 处理方法中，带 @MoneyInput 的参数必须同时带 @RequestParam（拦截器只识别这种写法）；类型为 BigDecimal 的参数
     * 必须带 @MoneyInput（否则 "1e3"、"-1" 会被默认绑定接受）。
     */
    static ArchRule moneyQueryParamsUseRequestParam(String root) {
        return methods()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .areMetaAnnotatedWith(RequestMapping.class)
                .should(new ArchCondition<JavaMethod>("查询金额参数写成 @RequestParam(\"名\") @MoneyInput BigDecimal") {
                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        for (JavaParameter parameter : method.getParameters()) {
                            boolean money = parameter.isAnnotatedWith(MoneyInput.class);
                            boolean requestParam = parameter.isAnnotatedWith(RequestParam.class);
                            if (money && !requestParam) {
                                events.add(SimpleConditionEvent.violated(
                                        method, method.getFullName() + " 的 @MoneyInput 参数缺少 @RequestParam"));
                            }
                            if (parameter.getRawType().isEquivalentTo(BigDecimal.class) && !money) {
                                events.add(SimpleConditionEvent.violated(
                                        method, method.getFullName() + " 的 BigDecimal 参数缺少 @MoneyInput"));
                            }
                        }
                    }
                })
                .allowEmptyShould(true)
                .as("查询金额只能用 @RequestParam(\"名\") @MoneyInput BigDecimal 接收（coding-standards 6-8 (c)）");
    }

    /** 6-8 规则 (d)：controller 处理方法参数的类型（含其嵌套类）若声明了 @MoneyInput 字段，该参数必须带 @RequestBody。 */
    static ArchRule moneyInputTypesOnlyAsRequestBody(String root) {
        return methods()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .areMetaAnnotatedWith(RequestMapping.class)
                .should(new ArchCondition<JavaMethod>("带 @MoneyInput 字段的参数类型只作 @RequestBody") {
                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        for (JavaParameter parameter : method.getParameters()) {
                            if (declaresMoneyInputField(parameter.getRawType())
                                    && !parameter.isAnnotatedWith(RequestBody.class)) {
                                events.add(SimpleConditionEvent.violated(
                                        method,
                                        method.getFullName() + " 的参数 "
                                                + parameter.getRawType().getSimpleName()
                                                + " 声明了 @MoneyInput 字段，必须作 @RequestBody"));
                            }
                        }
                    }
                })
                .allowEmptyShould(true)
                .as("带 @MoneyInput 字段的类只能作 @RequestBody（coding-standards 6-8 (d)，查询对象不支持金额）");
    }

    /** 类型本身或其嵌套类声明了 @MoneyInput 字段（record 组件上的注解会传到字段）。 */
    private static boolean declaresMoneyInputField(JavaClass type) {
        return declaresMoneyInputField(type.reflect());
    }

    private static boolean declaresMoneyInputField(Class<?> type) {
        if (type.isPrimitive() || type.isArray() || type.getName().startsWith("java.")) {
            return false;
        }
        for (Field field : type.getDeclaredFields()) {
            if (field.isAnnotationPresent(MoneyInput.class)) {
                return true;
            }
        }
        for (Class<?> nested : type.getDeclaredClasses()) {
            if (declaresMoneyInputField(nested)) {
                return true;
            }
        }
        return false;
    }

    /** 以 Request 结尾的类，或嵌套在这样的类中（任意层）。 */
    private static final DescribedPredicate<JavaClass> REQUEST_OR_NESTED_IN_REQUEST =
            new DescribedPredicate<>("以 Request 结尾或嵌套在以 Request 结尾的类中") {
                @Override
                public boolean test(JavaClass javaClass) {
                    Optional<JavaClass> current = Optional.of(javaClass);
                    while (current.isPresent()) {
                        if (current.get().getSimpleName().endsWith("Request")) {
                            return true;
                        }
                        current = current.get().getEnclosingClass();
                    }
                    return false;
                }
            };

    /** 6-13 规则 1：业务模块 dto 中带 {@code @JsonInclude(NON_NULL)} 组件的类必须标注 @ViewShaped。 */
    static ArchRule nonNullDtosAreViewShaped(String root) {
        return classes()
                .that()
                .resideInAPackage(root + ".*.dto..")
                .and(HAVE_NON_NULL_FIELD)
                .should()
                .beAnnotatedWith(ViewShaped.class)
                .allowEmptyShould(true)
                .as("带 @JsonInclude(NON_NULL) 组件的响应结构标注 @ViewShaped（coding-standards 6-13）");
    }

    /** 6-13 规则 2：@ViewShaped 类的构造器只能由本类（及其嵌套类）调用，外部只经静态工厂构造。 */
    static ArchRule viewShapedBuiltByFactories(String root) {
        return constructors()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .areDeclaredInClassesThat()
                .areAnnotatedWith(ViewShaped.class)
                .should(new ArchCondition<JavaConstructor>("只由本类及其嵌套类调用") {
                    @Override
                    public void check(JavaConstructor constructor, ConditionEvents events) {
                        JavaClass owner = constructor.getOwner();
                        for (JavaConstructorCall call : constructor.getCallsOfSelf()) {
                            if (!isSelfOrNested(call.getOriginOwner(), owner)) {
                                events.add(SimpleConditionEvent.violated(
                                        call, call.getDescription() + "：@ViewShaped 类只经本类的静态工厂构造"));
                            }
                        }
                    }
                })
                .allowEmptyShould(true)
                .as("@ViewShaped 类只经静态工厂构造（coding-standards 6-13）");
    }

    /** 6-13 规则 3：Optional 字段只允许出现在 @ViewShaped 类中，且必须带 {@code @JsonInclude(NON_NULL)}。 */
    static ArchRule optionalFieldsOnlyInViewShaped(String root) {
        return fields().that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .haveRawType(Optional.class)
                .should(new ArchCondition<JavaField>("位于 @ViewShaped 类中并带 @JsonInclude(NON_NULL)") {
                    @Override
                    public void check(JavaField field, ConditionEvents events) {
                        if (!field.getOwner().isAnnotatedWith(ViewShaped.class)) {
                            events.add(SimpleConditionEvent.violated(
                                    field, field.getFullName() + " 是 Optional，但所在类未标注 @ViewShaped"));
                        }
                        if (!isNonNull(field)) {
                            events.add(SimpleConditionEvent.violated(
                                    field, field.getFullName() + " 是 Optional，但未标注 @JsonInclude(NON_NULL)"));
                        }
                    }
                })
                .allowEmptyShould(true)
                .as("Optional 字段只用于 @ViewShaped 的视图内可空字段（coding-standards 6-13）");
    }

    private static boolean isNonNull(JavaField field) {
        return field.tryGetAnnotationOfType(JsonInclude.class)
                .map(include -> include.value() == JsonInclude.Include.NON_NULL)
                .orElse(false);
    }

    private static boolean isSelfOrNested(JavaClass caller, JavaClass owner) {
        Optional<JavaClass> current = Optional.of(caller);
        while (current.isPresent()) {
            if (current.get().equals(owner)) {
                return true;
            }
            current = current.get().getEnclosingClass();
        }
        return false;
    }

    private static final DescribedPredicate<JavaClass> HAVE_NON_NULL_FIELD =
            new DescribedPredicate<>("有 @JsonInclude(NON_NULL) 字段") {
                @Override
                public boolean test(JavaClass javaClass) {
                    return javaClass.getFields().stream().anyMatch(InkstoneArchitectureRules::isNonNull);
                }
            };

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

    /**
     * 操作日志的操作人展示名只经 {@code Operator} 工厂与 {@code OperationLogWriter} 写入：{@code OperationLog.setOperatorName} 只允许
     * {@code system.service.OperationLogService} 调用（coding-standards 7.1「操作日志」、database.md 4.48 取回规则的前提）。
     */
    static ArchRule operatorNameOnlySetByOperationLogService(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + "..")
                .and()
                .doNotHaveFullyQualifiedName(root + ".system.service.OperationLogService")
                .should()
                .callMethod(root + ".system.domain.OperationLog", "setOperatorName", String.class.getName())
                .as("OperationLog.setOperatorName 只允许 OperationLogService 调用（coding-standards 7.1）");
    }

    /** 图片与视频解析库只在上传处理子进程中运行，主进程不得用它们打开上传内容（architecture.md ADR-016）。 */
    static ArchRule mediaLibrariesOnlyInMediaPackage(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + "..")
                .and()
                .resideOutsideOfPackage(root + ".system.media..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "javax.imageio..", "com.twelvemonkeys..", "net.coobird.thumbnailator..", "org.mp4parser..")
                .as("图片 / 视频解析库只允许 system.media 使用（coding-standards 第 11 节、ADR-016）");
    }

    /** 子进程不启动 Spring，也没有数据库与外部服务的连接参数。 */
    static ArchRule mediaPackageIsStandalone(String root) {
        return noClasses()
                .that()
                .resideInAPackage(root + ".system.media..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", root + ".*.mapper..", pkg(root, "integration"))
                .as("system.media 不依赖 Spring、mapper、integration（coding-standards 第 11 节、ADR-016）");
    }

    /** 主进程只能由 {@code system.service} 引用入口类的类名；调用其中任何代码都会在主进程内解析上传内容。 */
    static ArchRule mediaPackageOnlyReferencedByEntryName(String root) {
        String media = root + ".system.media";
        return classes()
                .that()
                .resideInAPackage(root + "..")
                .and()
                .resideOutsideOfPackage(media + "..")
                .should(new ArchCondition<JavaClass>("只由 system.service 引用 MediaWorker 的类名") {
                    @Override
                    public void check(JavaClass origin, ConditionEvents events) {
                        boolean isService = origin.getPackageName().equals(root + ".system.service");
                        for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                            JavaClass target = dependency.getTargetClass();
                            if (target.getPackageName().startsWith(media)
                                    && !(isService && target.getFullName().equals(media + ".MediaWorker"))) {
                                events.add(SimpleConditionEvent.violated(origin, dependency.getDescription()));
                            }
                        }
                        for (JavaAccess<?> access : origin.getAccessesFromSelf()) {
                            if (access.getTargetOwner().getPackageName().startsWith(media)) {
                                events.add(SimpleConditionEvent.violated(origin, access.getDescription()));
                            }
                        }
                    }
                })
                .as("主进程不调用 system.media，只由 system.service 引用入口类的类名（coding-standards 第 11 节、ADR-016）");
    }

    private static String pkg(String root, String module) {
        return root + "." + module + "..";
    }
}
