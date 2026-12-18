package com.inkstone.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.inkstone.architecture.fixture.violation.cart.service.ReverseDependencyService;
import com.inkstone.architecture.fixture.violation.message.realtime.RealtimeUsingMapper;
import com.inkstone.architecture.fixture.violation.payment.consumer.ConsumerUsingIntegration;
import com.inkstone.architecture.fixture.violation.product.controller.ReachableMoneyQueryController;
import com.inkstone.architecture.fixture.violation.product.controller.RequestBodyNotNamedRequestController;
import com.inkstone.architecture.fixture.violation.product.dto.BigDecimalArrayAndMapRequest;
import com.inkstone.architecture.fixture.violation.product.dto.BigDecimalListRequest;
import com.inkstone.architecture.fixture.violation.product.dto.InheritedPriceRequest;
import com.inkstone.architecture.fixture.violation.product.dto.MutuallyReferencingRequest;
import com.inkstone.architecture.fixture.violation.product.dto.PolymorphicLineRequest;
import com.inkstone.architecture.fixture.violation.product.dto.SkuLinesRequest;
import com.inkstone.architecture.fixture.violation.product.dto.TwoLevelNestedWithoutMoneyInputRequest;
import com.inkstone.architecture.fixture.violation.product.dto.UnmarkedSkuInput;
import com.inkstone.architecture.fixture.violation.product.dto.UpdateSkuWithUnmarkedInputRequest;
import com.inkstone.architecture.fixture.violation.scheduler.SchedulerUsingIntegration;
import com.inkstone.architecture.fixture.violation.shop.dto.NotViewShapedBrief;
import com.inkstone.architecture.fixture.violation.system.media.MediaUsingSpring;
import com.inkstone.architecture.fixture.violation.system.service.OperatorNameWriter;
import com.inkstone.architecture.fixture.violation.system.service.ServiceCallingMediaWorker;
import com.inkstone.architecture.fixture.violation.system.service.ServiceUsingImageIo;
import com.inkstone.architecture.fixture.violation.system.service.ServiceUsingMediaInternals;
import com.inkstone.architecture.fixture.violation.system.service.ServiceUsingMediaLibraries;
import com.inkstone.architecture.fixture.violation.trade.controller.BigDecimalParamWithoutMoneyInputController;
import com.inkstone.architecture.fixture.violation.trade.controller.ControllerCallingOtherModule;
import com.inkstone.architecture.fixture.violation.trade.controller.ControllerUsingOwnMapper;
import com.inkstone.architecture.fixture.violation.trade.controller.MoneyParamWithoutRequestParamController;
import com.inkstone.architecture.fixture.violation.trade.controller.MoneyQueryObjectController;
import com.inkstone.architecture.fixture.violation.trade.domain.DomainUsingSpring;
import com.inkstone.architecture.fixture.violation.trade.domain.DoubleAmount;
import com.inkstone.architecture.fixture.violation.trade.domain.UtilDateHolder;
import com.inkstone.architecture.fixture.violation.trade.dto.ConstructedOutsideFactory;
import com.inkstone.architecture.fixture.violation.trade.dto.CreateOrderWithoutMoneyInputRequest;
import com.inkstone.architecture.fixture.violation.trade.dto.OptionalOutsideViewShaped;
import com.inkstone.architecture.fixture.violation.trade.dto.RefundWithoutMoneyInputRequest;
import com.inkstone.architecture.fixture.violation.trade.service.MediaWorkerNameOutsideService;
import com.inkstone.architecture.fixture.violation.trade.service.ServiceUsingForeignMapper;
import com.inkstone.architecture.fixture.violation.trade.service.ServiceUsingRabbitTemplate;
import com.inkstone.architecture.fixture.violation.trade.service.ServiceUsingRedisTemplate;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * 证明规则既能拦住违规、又不误报（T-001 DoD、CR-T-001 问题 2）：
 * violation 夹具每个类只违反一条子规则，单独导入后断言恰好该规则失败、其余规则通过；compliant 夹具在全部规则下通过。
 */
class ArchitectureRulesSelfTest {

    private static final String VIOLATION_ROOT = "com.inkstone.architecture.fixture.violation";
    private static final String COMPLIANT_ROOT = "com.inkstone.architecture.fixture.compliant";

    private static final String DIRECTION = "moduleDependencyDirection";
    private static final String ENTRY = "entryLayersOnlyCallOwnModule";
    private static final String MAPPER = "mappersOnlyUsedByOwnModule";
    private static final String DOMAIN = "domainIsFrameworkFree";
    private static final String REDIS_RABBIT = "noDirectRedisOrRabbitTemplate";
    private static final String MONEY = "moneyFieldsAreBigDecimal";
    private static final String DATE = "noJavaUtilDate";
    private static final String MONEY_INPUT = "requestMoneyFieldsUseMoneyInput";
    private static final String MONEY_QUERY_PARAM = "moneyQueryParamsUseRequestParam";
    private static final String MONEY_BODY_ONLY = "moneyInputTypesOnlyAsRequestBody";
    private static final String VIEW_SHAPED = "nonNullDtosAreViewShaped";
    private static final String VIEW_FACTORY = "viewShapedBuiltByFactories";
    private static final String VIEW_OPTIONAL = "optionalFieldsOnlyInViewShaped";
    private static final String OPERATOR_NAME = "operatorNameOnlySetByOperationLogService";
    private static final String MEDIA_LIBRARIES = "mediaLibrariesOnlyInMediaPackage";
    private static final String MEDIA_STANDALONE = "mediaPackageIsStandalone";
    private static final String MEDIA_ENTRY = "mediaPackageOnlyReferencedByEntryName";

    static Stream<Arguments> violations() {
        return Stream.of(
                Arguments.of(DIRECTION, ReverseDependencyService.class),
                Arguments.of(ENTRY, ControllerUsingOwnMapper.class),
                Arguments.of(ENTRY, ControllerCallingOtherModule.class),
                Arguments.of(ENTRY, ConsumerUsingIntegration.class),
                Arguments.of(ENTRY, RealtimeUsingMapper.class),
                Arguments.of(ENTRY, SchedulerUsingIntegration.class),
                Arguments.of(MAPPER, ServiceUsingForeignMapper.class),
                Arguments.of(DOMAIN, DomainUsingSpring.class),
                Arguments.of(REDIS_RABBIT, ServiceUsingRedisTemplate.class),
                Arguments.of(REDIS_RABBIT, ServiceUsingRabbitTemplate.class),
                Arguments.of(MONEY, DoubleAmount.class),
                Arguments.of(DATE, UtilDateHolder.class),
                Arguments.of(MONEY_INPUT, RefundWithoutMoneyInputRequest.class),
                Arguments.of(MONEY_INPUT, CreateOrderWithoutMoneyInputRequest.class),
                Arguments.of(MONEY_INPUT, UnmarkedSkuInput.class),
                Arguments.of(MONEY_INPUT, UpdateSkuWithUnmarkedInputRequest.class),
                Arguments.of(MONEY_INPUT, TwoLevelNestedWithoutMoneyInputRequest.class),
                Arguments.of(MONEY_INPUT, BigDecimalListRequest.class),
                Arguments.of(MONEY_INPUT, BigDecimalArrayAndMapRequest.class),
                Arguments.of(MONEY_INPUT, MutuallyReferencingRequest.class),
                Arguments.of(MONEY_INPUT, SkuLinesRequest.class),
                Arguments.of(MONEY_INPUT, InheritedPriceRequest.class),
                Arguments.of(MONEY_INPUT, PolymorphicLineRequest.class),
                Arguments.of(MONEY_QUERY_PARAM, MoneyParamWithoutRequestParamController.class),
                Arguments.of(MONEY_QUERY_PARAM, BigDecimalParamWithoutMoneyInputController.class),
                Arguments.of(MONEY_BODY_ONLY, MoneyQueryObjectController.class),
                Arguments.of(MONEY_BODY_ONLY, ReachableMoneyQueryController.class),
                Arguments.of(MONEY_BODY_ONLY, RequestBodyNotNamedRequestController.class),
                Arguments.of(VIEW_SHAPED, NotViewShapedBrief.class),
                Arguments.of(VIEW_FACTORY, ConstructedOutsideFactory.class),
                Arguments.of(VIEW_OPTIONAL, OptionalOutsideViewShaped.class),
                Arguments.of(OPERATOR_NAME, OperatorNameWriter.class),
                Arguments.of(MEDIA_LIBRARIES, ServiceUsingImageIo.class),
                Arguments.of(MEDIA_LIBRARIES, ServiceUsingMediaLibraries.class),
                Arguments.of(MEDIA_STANDALONE, MediaUsingSpring.class),
                Arguments.of(MEDIA_ENTRY, ServiceCallingMediaWorker.class),
                Arguments.of(MEDIA_ENTRY, ServiceUsingMediaInternals.class),
                Arguments.of(MEDIA_ENTRY, MediaWorkerNameOutsideService.class));
    }

    @ParameterizedTest(name = "{1} 只违反 {0}")
    @MethodSource("violations")
    @DisplayName("每个违规夹具恰好被对应的一条规则拦截")
    void eachViolationIsCaughtByExactlyItsRule(String expectedRule, Class<?> violator) {
        JavaClasses classes = new ClassFileImporter().importClasses(withNestedClasses(violator));

        Map<String, ArchRule> rules = rules(VIOLATION_ROOT);
        EvaluationResult expected = rules.get(expectedRule).evaluate(classes);
        assertThat(expected.hasViolation())
                .as("%s 应被 %s 拦截", violator.getSimpleName(), expectedRule)
                .isTrue();
        assertThat(expected.getFailureReport().toString()).contains(violator.getSimpleName());

        rules.forEach((name, rule) -> {
            if (!name.equals(expectedRule)) {
                assertThat(rule.evaluate(classes).hasViolation())
                        .as("%s 不应违反 %s", violator.getSimpleName(), name)
                        .isFalse();
            }
        });
    }

    static Stream<Arguments> moneyViolationPaths() {
        return Stream.of(
                Arguments.of(
                        MONEY_INPUT,
                        CreateOrderWithoutMoneyInputRequest.class,
                        List.of("CreateOrderWithoutMoneyInputRequest.items[] → CreateOrderWithoutMoneyInputRequest.Item"
                                + ".expectedPrice 是 BigDecimal，缺少 @MoneyInput")),
                Arguments.of(
                        MONEY_INPUT,
                        UpdateSkuWithUnmarkedInputRequest.class,
                        List.of("UpdateSkuWithUnmarkedInputRequest.sku → UnmarkedSkuInput.price 是 BigDecimal")),
                Arguments.of(MONEY_INPUT, UnmarkedSkuInput.class, List.of("UnmarkedSkuInput.price 是 BigDecimal")),
                Arguments.of(
                        MONEY_INPUT,
                        TwoLevelNestedWithoutMoneyInputRequest.class,
                        List.of(
                                "TwoLevelNestedWithoutMoneyInputRequest.shipment → TwoLevelNestedWithoutMoneyInputRequest"
                                        + ".Shipment.fee → TwoLevelNestedWithoutMoneyInputRequest.Fee.amount 是 BigDecimal")),
                Arguments.of(
                        MONEY_INPUT,
                        BigDecimalListRequest.class,
                        List.of("BigDecimalListRequest.prices 的元素类型为 BigDecimal")),
                Arguments.of(
                        MONEY_INPUT,
                        BigDecimalArrayAndMapRequest.class,
                        List.of(
                                "BigDecimalArrayAndMapRequest.refunds 的元素类型为 BigDecimal",
                                "BigDecimalArrayAndMapRequest.fees 的元素类型为 BigDecimal",
                                "BigDecimalArrayAndMapRequest.tiers 的元素类型为 BigDecimal")),
                Arguments.of(
                        MONEY_INPUT,
                        MutuallyReferencingRequest.class,
                        List.of("MutuallyReferencingRequest.node → MutuallyReferencingRequest.Node.links[] → "
                                + "MutuallyReferencingRequest.Link.amount 是 BigDecimal")),
                Arguments.of(
                        MONEY_INPUT,
                        SkuLinesRequest.class,
                        List.of("SkuLinesRequest.lines[] → SkuLine.price 是 BigDecimal，缺少 @MoneyInput")),
                Arguments.of(
                        MONEY_INPUT,
                        InheritedPriceRequest.class,
                        List.of("InheritedPriceRequest（继承 BasePriceForm）.price 是 BigDecimal，缺少 @MoneyInput")),
                Arguments.of(
                        MONEY_INPUT,
                        PolymorphicLineRequest.class,
                        List.of("PolymorphicLineRequest.line 的类型 PriceLine 是接口或抽象类")),
                Arguments.of(
                        MONEY_BODY_ONLY,
                        ReachableMoneyQueryController.class,
                        List.of("的参数 Query 可达 @MoneyInput 字段（ReachableMoneyQueryController.Query.range → "
                                + "ReachableMoneyQueryController.PriceRange.min），必须作 @RequestBody")),
                Arguments.of(
                        MONEY_BODY_ONLY,
                        RequestBodyNotNamedRequestController.class,
                        List.of("的 @RequestBody 参数类型 PriceForm 不以 Request 结尾")));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("moneyViolationPaths")
    @DisplayName("金额规则 (b)(d) 的违规信息写出完整可达路径；互相引用的子结构展开后结束")
    void moneyViolationsReportReachablePath(String rule, Class<?> violator, List<String> expectedMessages) {
        JavaClasses classes = new ClassFileImporter().importClasses(withNestedClasses(violator));

        String report = rules(VIOLATION_ROOT)
                .get(rule)
                .evaluate(classes)
                .getFailureReport()
                .toString();

        assertThat(report).contains(expectedMessages);
    }

    @Test
    @DisplayName("合规依赖（向下调用 service、入口调本模块 service、common 使用模板、BigDecimal 金额）不被误报")
    void compliantFixturesPassAllRules() {
        JavaClasses classes = new ClassFileImporter().importPackages(COMPLIANT_ROOT);

        assertThat(classes).isNotEmpty();
        rules(COMPLIANT_ROOT)
                .forEach((name, rule) ->
                        assertThatCode(() -> rule.check(classes)).as(name).doesNotThrowAnyException());
    }

    /** 夹具连同其嵌套类一起导入（嵌套类中的违规也要能被看到）。 */
    private static List<Class<?>> withNestedClasses(Class<?> type) {
        List<Class<?>> all = new ArrayList<>();
        all.add(type);
        for (Class<?> nested : type.getDeclaredClasses()) {
            all.addAll(withNestedClasses(nested));
        }
        return all;
    }

    private static Map<String, ArchRule> rules(String root) {
        Map<String, Function<String, ArchRule>> factories = new LinkedHashMap<>();
        factories.put(DIRECTION, InkstoneArchitectureRules::moduleDependencyDirection);
        factories.put(ENTRY, InkstoneArchitectureRules::entryLayersOnlyCallOwnModule);
        factories.put(MAPPER, InkstoneArchitectureRules::mappersOnlyUsedByOwnModule);
        factories.put(DOMAIN, InkstoneArchitectureRules::domainIsFrameworkFree);
        factories.put(REDIS_RABBIT, InkstoneArchitectureRules::noDirectRedisOrRabbitTemplate);
        factories.put(MONEY, InkstoneArchitectureRules::moneyFieldsAreBigDecimal);
        factories.put(DATE, InkstoneArchitectureRules::noJavaUtilDate);
        factories.put(MONEY_INPUT, InkstoneArchitectureRules::requestMoneyFieldsUseMoneyInput);
        factories.put(MONEY_QUERY_PARAM, InkstoneArchitectureRules::moneyQueryParamsUseRequestParam);
        factories.put(MONEY_BODY_ONLY, InkstoneArchitectureRules::moneyInputTypesOnlyAsRequestBody);
        factories.put(VIEW_SHAPED, InkstoneArchitectureRules::nonNullDtosAreViewShaped);
        factories.put(VIEW_FACTORY, InkstoneArchitectureRules::viewShapedBuiltByFactories);
        factories.put(VIEW_OPTIONAL, InkstoneArchitectureRules::optionalFieldsOnlyInViewShaped);
        factories.put(OPERATOR_NAME, InkstoneArchitectureRules::operatorNameOnlySetByOperationLogService);
        factories.put(MEDIA_LIBRARIES, InkstoneArchitectureRules::mediaLibrariesOnlyInMediaPackage);
        factories.put(MEDIA_STANDALONE, InkstoneArchitectureRules::mediaPackageIsStandalone);
        factories.put(MEDIA_ENTRY, InkstoneArchitectureRules::mediaPackageOnlyReferencedByEntryName);
        Map<String, ArchRule> rules = new LinkedHashMap<>();
        factories.forEach((name, factory) -> rules.put(name, factory.apply(root)));
        return rules;
    }
}
