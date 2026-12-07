package com.inkstone.common.config;

import com.inkstone.common.money.DecimalScale;
import com.inkstone.common.time.BeijingTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * 全局 Jackson 模块：时刻统一输出为北京时间、精确到秒、带 +08:00 偏移（api.md 1.6）；BigDecimal（金额与比例）输出为
 * 2 位小数字符串，例外字段按 {@link DecimalScale}（api.md 1.7）。
 *
 * <p>snake_case 与 null 不省略在 application.yml 的 spring.jackson 中配置。
 */
@Component
public final class InkstoneJacksonModule extends SimpleModule {

    private static final long serialVersionUID = 1L;

    static final DateTimeFormatter OFFSET_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    public InkstoneJacksonModule() {
        super("inkstone");
        addSerializer(OffsetDateTime.class, new BeijingOffsetDateTimeSerializer());
        addSerializer(BigDecimal.class, new DecimalStringSerializer());
    }

    static final class BeijingOffsetDateTimeSerializer extends StdSerializer<OffsetDateTime> {

        BeijingOffsetDateTimeSerializer() {
            super(OffsetDateTime.class);
        }

        @Override
        public void serialize(OffsetDateTime value, JsonGenerator generator, SerializationContext context) {
            generator.writeString(value.atZoneSameInstant(BeijingTime.ZONE)
                    .truncatedTo(ChronoUnit.SECONDS)
                    .format(OFFSET_DATE_TIME_FORMAT));
        }
    }

    /**
     * BigDecimal 在本项目只表示金额与比例（coding-standards 6-8），默认按 2 位小数输出字符串，如 "6800.00"、"5.00"；字段标注
     * {@link DecimalScale} 时按其位数输出（api.md 1.7 例外表，如 {@code cost_amount} 6 位）。
     *
     * <p>舍入会改变数值（如 16.666 → 16.67）说明计算处漏了 setScale：按 HALF_UP 照常输出、不中断响应，但记 ERROR（含类名与字段名）
     * 以便按缺陷修复；只有末尾 0 的值（如 6800.0000）不记日志。
     */
    static final class DecimalStringSerializer extends StdSerializer<BigDecimal> {

        private static final Logger log = LoggerFactory.getLogger(DecimalStringSerializer.class);

        static final int DEFAULT_SCALE = 2;

        private final int scale;
        private final String location;

        DecimalStringSerializer() {
            this(DEFAULT_SCALE, "?");
        }

        private DecimalStringSerializer(int scale, String location) {
            super(BigDecimal.class);
            this.scale = scale;
            this.location = location;
        }

        @Override
        public ValueSerializer<?> createContextual(SerializationContext context, BeanProperty property) {
            if (property == null) {
                return this;
            }
            DecimalScale annotation = property.getAnnotation(DecimalScale.class);
            int propertyScale = annotation == null ? DEFAULT_SCALE : annotation.value();
            AnnotatedMember member = property.getMember();
            String owner = member == null ? "?" : member.getDeclaringClass().getName();
            return new DecimalStringSerializer(propertyScale, owner + "." + property.getName());
        }

        @Override
        public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) {
            BigDecimal scaled = value.setScale(scale, RoundingMode.HALF_UP);
            if (scaled.compareTo(value) != 0) {
                log.error("BigDecimal 输出时舍入改变了数值（计算处漏了 setScale）：{} 原值 {} → {}", location, value, scaled);
            }
            generator.writeString(scaled.toPlainString());
        }
    }
}
