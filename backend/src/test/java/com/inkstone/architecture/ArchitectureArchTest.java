package com.inkstone.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** 生产代码的分层与依赖规则；违反即构建失败（coding-standards 3.1）。 */
@AnalyzeClasses(packages = "com.inkstone", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureArchTest {

    private static final String ROOT = "com.inkstone";

    @ArchTest
    static final ArchRule moduleDependencyDirection = InkstoneArchitectureRules.moduleDependencyDirection(ROOT);

    @ArchTest
    static final ArchRule entryLayersOnlyCallOwnModule = InkstoneArchitectureRules.entryLayersOnlyCallOwnModule(ROOT);

    @ArchTest
    static final ArchRule mappersOnlyUsedByOwnModule = InkstoneArchitectureRules.mappersOnlyUsedByOwnModule(ROOT);

    @ArchTest
    static final ArchRule domainIsFrameworkFree = InkstoneArchitectureRules.domainIsFrameworkFree(ROOT);

    @ArchTest
    static final ArchRule noDirectRedisOrRabbitTemplate = InkstoneArchitectureRules.noDirectRedisOrRabbitTemplate(ROOT);

    @ArchTest
    static final ArchRule moneyFieldsAreBigDecimal = InkstoneArchitectureRules.moneyFieldsAreBigDecimal(ROOT);

    @ArchTest
    static final ArchRule requestMoneyFieldsUseMoneyInput =
            InkstoneArchitectureRules.requestMoneyFieldsUseMoneyInput(ROOT);

    @ArchTest
    static final ArchRule moneyQueryParamsUseRequestParam =
            InkstoneArchitectureRules.moneyQueryParamsUseRequestParam(ROOT);

    @ArchTest
    static final ArchRule moneyInputTypesOnlyAsRequestBody =
            InkstoneArchitectureRules.moneyInputTypesOnlyAsRequestBody(ROOT);

    @ArchTest
    static final ArchRule nonNullDtosAreViewShaped = InkstoneArchitectureRules.nonNullDtosAreViewShaped(ROOT);

    @ArchTest
    static final ArchRule viewShapedBuiltByFactories = InkstoneArchitectureRules.viewShapedBuiltByFactories(ROOT);

    @ArchTest
    static final ArchRule optionalFieldsOnlyInViewShaped =
            InkstoneArchitectureRules.optionalFieldsOnlyInViewShaped(ROOT);

    @ArchTest
    static final ArchRule noJavaUtilDate = InkstoneArchitectureRules.noJavaUtilDate(ROOT);

    @ArchTest
    static final ArchRule operatorNameOnlySetByOperationLogService =
            InkstoneArchitectureRules.operatorNameOnlySetByOperationLogService(ROOT);

    @ArchTest
    static final ArchRule mediaLibrariesOnlyInMediaPackage =
            InkstoneArchitectureRules.mediaLibrariesOnlyInMediaPackage(ROOT);

    @ArchTest
    static final ArchRule mediaPackageIsStandalone = InkstoneArchitectureRules.mediaPackageIsStandalone(ROOT);

    @ArchTest
    static final ArchRule mediaPackageOnlyReferencedByEntryName =
            InkstoneArchitectureRules.mediaPackageOnlyReferencedByEntryName(ROOT);
}
