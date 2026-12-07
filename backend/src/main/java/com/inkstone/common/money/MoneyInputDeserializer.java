package com.inkstone.common.money;

import java.math.BigDecimal;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;

/**
 * {@link MoneyInput} 字段的反序列化器：非字符串或格式不符时抛 Jackson 的输入不匹配异常，由全局异常处理器取 JSON 路径转为
 * 40001 + {@code errors[{field, code: INVALID}]}。
 */
public class MoneyInputDeserializer extends StdDeserializer<BigDecimal> {

    public MoneyInputDeserializer() {
        super(BigDecimal.class);
    }

    @Override
    public BigDecimal deserialize(JsonParser parser, DeserializationContext context) {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return (BigDecimal) context.handleUnexpectedToken(BigDecimal.class, parser);
        }
        String text = parser.getString();
        if (!MoneyInputs.PATTERN.matcher(text).matches()) {
            return (BigDecimal) context.handleWeirdStringValue(BigDecimal.class, text, "金额必须是最多 2 位小数的非负数字字符串");
        }
        return new BigDecimal(text);
    }
}
