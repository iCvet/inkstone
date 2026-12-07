package com.inkstone.common.config;

import com.inkstone.common.time.BeijingTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * 全局 Jackson 模块：时刻统一输出为北京时间、精确到秒、带 +08:00 偏移（api.md 1.6）；BigDecimal（金额与比例）输出为
 * 2 位小数字符串（api.md 1.7）。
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
        addSerializer(BigDecimal.class, new TwoDecimalStringSerializer());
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

    /** 金额与比例一律是 DECIMAL(12,2) / DECIMAL(5,2)，按 2 位小数输出字符串，如 "6800.00"、"5.00"。 */
    static final class TwoDecimalStringSerializer extends StdSerializer<BigDecimal> {

        TwoDecimalStringSerializer() {
            super(BigDecimal.class);
        }

        @Override
        public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) {
            generator.writeString(value.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
    }
}
