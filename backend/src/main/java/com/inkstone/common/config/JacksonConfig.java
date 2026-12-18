package com.inkstone.common.config;

import java.math.BigDecimal;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

/**
 * 全局 JSON 反序列化收紧（api.md 2.2「字段类型或格式不符 → 40001 {@code INVALID}」）：请求体字段必须是声明的 JSON 类型，不做标量之间的
 * 宽松转换——字符串字段传数字 / 布尔、布尔字段传数字 / 字符串、数值字段传字符串 / 布尔 / 小数（整数字段）都按字段类型错误处理，由全局异常处理器
 * 转为 40001 + 该字段的 JSON 路径。整数传给小数字段（{@code 1} → {@code 1.0}）不属宽松转换，照常接受；枚举另由
 * {@code spring.jackson.datatype.enum.fail-on-numbers-for-enums} 拒绝数字下标。
 *
 * <p><b>{@code BigDecimal} 例外</b>：{@link InkstoneJacksonModule} 把全部 {@code BigDecimal} 写成字符串（{@code "6800.00"}），本应用写出的
 * JSON（幂等结果、事件载荷、缓存）须能用同一 {@code JsonMapper} 读回，因此 {@code BigDecimal} 照常接受字符串。这不放宽请求：请求中的金额字段
 * 一律带 {@code @MoneyInput}（ArchUnit 规则保证），由其反序列化器只收符合格式的字符串；不改变全局 {@code BigDecimal} 反序列化
 * （coding-standards 6-8）。其余类型由本应用写出的形状与声明类型一致（时刻、日期为字符串且其反序列化器本就读字符串），不受收紧影响。
 */
@Configuration(proxyBeanMethods = false)
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer strictScalarCoercion() {
        return builder -> builder.disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                // ALLOW_COERCION_OF_SCALARS 不管字符串字段：数字、布尔转字符串要单独禁止
                .withCoercionConfig(
                        LogicalType.Textual,
                        config -> config.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
                // 按类配置优先于上面的全局开关：读回本应用写出的字符串金额
                .withCoercionConfig(
                        BigDecimal.class,
                        config -> config.setCoercion(CoercionInputShape.String, CoercionAction.TryConvert));
    }
}
