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
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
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
     * 6-8 规则 (b)（V1.5 可达性规则）：以 {@code ..dto..} 中类名以 {@code Request} 或 {@code Input} 结尾的类为起点，沿字段类型递归展开（嵌套类、
     * 泛型实参、数组元素；只展开 {@code com.inkstone} 下的非枚举类型，按类型去重；每个类型含沿父类链继承的字段），可达类型中的
     * {@code BigDecimal} 字段必须带 @MoneyInput，且不得有元素类型为 {@code BigDecimal} 的容器或数组字段；字段类型不得为接口或抽象类（多态
     * 子结构的实现类无法沿字段到达）。违规信息写出完整可达路径。
     */
    static ArchRule requestMoneyFieldsUseMoneyInput(String root) {
        return classes()
                .that()
                .resideInAPackage(root + ".*.dto..")
                .and(REQUEST_BODY_START)
                .should(new ArchCondition<JavaClass>("可达的 BigDecimal 字段带 @MoneyInput，且金额不作容器或数组元素") {
                    @Override
                    public void check(JavaClass start, ConditionEvents events) {
                        forEachReachableField(List.of(start.reflect()), (field, path) -> {
                            if (field.getType() == BigDecimal.class && !field.isAnnotationPresent(MoneyInput.class)) {
                                events.add(SimpleConditionEvent.violated(start, path + " 是 BigDecimal，缺少 @MoneyInput"));
                            }
                            if (hasBigDecimalElement(field.getGenericType())) {
                                events.add(SimpleConditionEvent.violated(
                                        start, path + " 的元素类型为 BigDecimal，金额须包成带 @MoneyInput 字段的子结构"));
                            }
                            expandableTypes(field.getGenericType(), false, (target, isElement) -> {
                                if (target.isInterface() || Modifier.isAbstract(target.getModifiers())) {
                                    events.add(SimpleConditionEvent.violated(
                                            start,
                                            path + " 的类型 " + displayName(target)
                                                    + " 是接口或抽象类，其实现无法沿字段展开，请求体子结构须为具体类型（record）"));
                                }
                            });
                            return false;
                        });
                    }
                })
                .allowEmptyShould(true)
                .as("请求体可达的 BigDecimal 金额字段必须标注 @MoneyInput，且不作容器或数组元素（coding-standards 6-8 (b)、api.md 1.7）");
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

    /**
     * 6-8 规则 (d)（V1.5 收紧）：controller 处理方法参数的类型声明了 @MoneyInput 字段、或按 (b) 的方式可达带 @MoneyInput 字段的类型时，该参数必须带
     * {@code @RequestBody}；{@code @RequestBody} 参数的类型必须以 {@code Request} 结尾（使其成为 (b) 的起点，不能绕开）。
     */
    static ArchRule moneyInputTypesOnlyAsRequestBody(String root) {
        return methods()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(root + "..")
                .and()
                .areMetaAnnotatedWith(RequestMapping.class)
                .should(
                        new ArchCondition<JavaMethod>(
                                "可达 @MoneyInput 字段的参数只作 @RequestBody，@RequestBody 参数类型以 Request 结尾") {
                            @Override
                            public void check(JavaMethod method, ConditionEvents events) {
                                Type[] types = method.reflect().getGenericParameterTypes();
                                for (JavaParameter parameter : method.getParameters()) {
                                    String name = parameter.getRawType().getSimpleName();
                                    if (parameter.isAnnotatedWith(RequestBody.class)) {
                                        if (!name.endsWith("Request")) {
                                            events.add(SimpleConditionEvent.violated(
                                                    method,
                                                    method.getFullName() + " 的 @RequestBody 参数类型 " + name
                                                            + " 不以 Request 结尾"));
                                        }
                                        continue;
                                    }
                                    Optional<String> moneyPath = findMoneyInputField(types[parameter.getIndex()]);
                                    moneyPath.ifPresent(path -> events.add(SimpleConditionEvent.violated(
                                            method,
                                            method.getFullName() + " 的参数 " + name + " 可达 @MoneyInput 字段（" + path
                                                    + "），必须作 @RequestBody")));
                                }
                            }
                        })
                .allowEmptyShould(true)
                .as("可达 @MoneyInput 字段的类型只能作 @RequestBody，且 @RequestBody 参数类型以 Request 结尾（coding-standards 6-8 (d)）");
    }

    /** (b) 的起点：类名以 Request 或 Input 结尾。 */
    private static final DescribedPredicate<JavaClass> REQUEST_BODY_START =
            new DescribedPredicate<>("类名以 Request 或 Input 结尾") {
                @Override
                public boolean test(JavaClass javaClass) {
                    String name = javaClass.getSimpleName();
                    return name.endsWith("Request") || name.endsWith("Input");
                }
            };

    /** 从 {@code type} 出发按 (b) 的方式展开，返回第一个带 @MoneyInput 的字段的路径。 */
    private static Optional<String> findMoneyInputField(Type type) {
        List<Class<?>> starts = new ArrayList<>();
        expandableTypes(type, false, (target, isElement) -> starts.add(target));
        String[] found = new String[1];
        forEachReachableField(starts, (field, path) -> {
            if (field.isAnnotationPresent(MoneyInput.class)) {
                found[0] = path;
                return true;
            }
            return false;
        });
        return Optional.ofNullable(found[0]);
    }

    /** 访问一个可达字段；返回 {@code true} 时停止展开。 */
    @FunctionalInterface
    private interface ReachableFieldVisitor {
        boolean visit(Field field, String path);
    }

    /**
     * 从各起点沿实例字段的类型递归展开（嵌套类、泛型实参、数组元素；只展开 {@code com.inkstone} 下的非枚举类型），对每个可达类型的每个实例字段
     * （含沿父类链继承的、父类在 {@code com.inkstone} 下的字段）调用 {@code visitor}，路径形如 {@code CreateSkuRequest.skus[] → SkuInput.price}，
     * 继承的字段写作 {@code PriceRequest（继承 BasePriceForm）.price}。每个类型只展开一次，互相引用不会死循环。
     */
    private static void forEachReachableField(List<Class<?>> starts, ReachableFieldVisitor visitor) {
        Set<Class<?>> visited = new HashSet<>();
        for (Class<?> start : starts) {
            if (visitReachable(start, "", visited, visitor)) {
                return;
            }
        }
    }

    private static boolean visitReachable(
            Class<?> type, String prefix, Set<Class<?>> visited, ReachableFieldVisitor visitor) {
        if (!visited.add(type)) {
            return false;
        }
        for (Field field : instanceFields(type)) {
            String owner = field.getDeclaringClass() == type
                    ? displayName(type)
                    : displayName(type) + "（继承 " + displayName(field.getDeclaringClass()) + "）";
            String path = prefix + owner + "." + field.getName();
            if (visitor.visit(field, path)) {
                return true;
            }
            List<Map.Entry<Class<?>, Boolean>> next = new ArrayList<>();
            expandableTypes(
                    field.getGenericType(), false, (target, isElement) -> next.add(Map.entry(target, isElement)));
            for (Map.Entry<Class<?>, Boolean> target : next) {
                String nextPrefix = path + (target.getValue() ? "[]" : "") + " → ";
                if (visitReachable(target.getKey(), nextPrefix, visited, visitor)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 本类及沿父类链（只到 {@code com.inkstone} 下的父类）声明的实例字段，本类的在前。 */
    private static List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type;
                current != null && current.getName().startsWith(EXPANDED_PACKAGE);
                current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                    fields.add(field);
                }
            }
        }
        return fields;
    }

    /** 列出 {@code type} 中要继续展开的类型；{@code isElement} 表示它是容器的泛型实参或数组元素。 */
    private static void expandableTypes(Type type, boolean isElement, BiConsumer<Class<?>, Boolean> sink) {
        switch (type) {
            case Class<?> c when c.isArray() -> expandableTypes(c.getComponentType(), true, sink);
            case Class<?> c -> {
                if (!c.isPrimitive() && !c.isEnum() && c.getName().startsWith(EXPANDED_PACKAGE)) {
                    sink.accept(c, isElement);
                }
            }
            case ParameterizedType p -> {
                expandableTypes(p.getRawType(), isElement, sink);
                for (Type argument : p.getActualTypeArguments()) {
                    expandableTypes(argument, true, sink);
                }
            }
            case GenericArrayType g -> expandableTypes(g.getGenericComponentType(), true, sink);
            case WildcardType w -> {
                for (Type bound : w.getUpperBounds()) {
                    expandableTypes(bound, isElement, sink);
                }
            }
            default -> {
                // 类型变量：请求 DTO 不使用泛型参数，不展开
            }
        }
    }

    /** 字段类型中是否有以 BigDecimal 为元素的容器（泛型实参）或数组，含多层嵌套。 */
    private static boolean hasBigDecimalElement(Type type) {
        return switch (type) {
            case Class<?> c when c.isArray() -> isOrHasBigDecimal(c.getComponentType());
            case ParameterizedType p ->
                Arrays.stream(p.getActualTypeArguments()).anyMatch(InkstoneArchitectureRules::isOrHasBigDecimal);
            case GenericArrayType g -> isOrHasBigDecimal(g.getGenericComponentType());
            case WildcardType w ->
                Arrays.stream(w.getUpperBounds()).anyMatch(InkstoneArchitectureRules::hasBigDecimalElement);
            default -> false;
        };
    }

    private static boolean isOrHasBigDecimal(Type type) {
        if (type instanceof WildcardType w) {
            return Arrays.stream(w.getUpperBounds()).anyMatch(InkstoneArchitectureRules::isOrHasBigDecimal);
        }
        return type == BigDecimal.class || hasBigDecimalElement(type);
    }

    /** 嵌套类带上外层类名，如 {@code CreateOrderRequest.Item}。 */
    private static String displayName(Class<?> type) {
        Class<?> enclosing = type.getEnclosingClass();
        return enclosing == null ? type.getSimpleName() : displayName(enclosing) + "." + type.getSimpleName();
    }

    /** (b) 展开的范围：只展开本项目的类型，{@code java.*} 等为终点。 */
    private static final String EXPANDED_PACKAGE = "com.inkstone.";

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
