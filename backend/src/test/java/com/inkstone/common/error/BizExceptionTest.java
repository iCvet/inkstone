package com.inkstone.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BizExceptionTest {

    @Test
    @DisplayName("无 data 的错误码：文案即统一文案，data 与 fieldErrors 为空")
    void withoutData() {
        BizException ex = new BizException(ErrorCode.DATA_CHANGED);

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DATA_CHANGED);
        assertThat(ex.getMessage()).isEqualTo("数据已变化，请刷新后重试");
        assertThat(ex.getData()).isEmpty();
        assertThat(ex.getFieldErrors()).isEmpty();
    }

    @Test
    @DisplayName("of(...).with(key, value) 按键传值：保持放入顺序、允许 null 值，文案按同名键渲染")
    void withPutsKeysInOrderAndRendersPlaceholders() {
        BizException ex = BizException.of(ErrorCode.TRADE_PENDING_ORDER_LIMIT)
                .with("pending_count", 5)
                .with("limit", null);

        assertThat(ex.getData().keySet()).containsExactly("pending_count", "limit");
        assertThat(ex.getData()).containsEntry("pending_count", 5);
        assertThat(ex.getData().get("limit")).isNull();
        assertThat(ex.getMessage()).isEqualTo("您有 5 笔待支付订单，请先完成支付或取消");
    }

    @Test
    @DisplayName("文案渲染：BigDecimal 按 2 位小数（与 JSON 一致）")
    void rendersBigDecimalWithTwoDecimals() {
        BizException ex = BizException.of(ErrorCode.TRADE_PRICE_CHANGED).with("current_price", new BigDecimal("6900"));

        assertThat(ex.getMessage()).isEqualTo("价格已变化，当前价格 ¥6900.00");
    }

    @Test
    @DisplayName("文案渲染：OffsetDateTime 按北京时间 yyyy-MM-dd HH:mm:ss；其余 String.valueOf")
    void rendersDateTimeInBeijingTime() {
        String rendered = MessageTemplate.render(
                "{at} / {n}", Map.of("at", OffsetDateTime.parse("2026-11-21T06:35:12Z"), "n", 3));

        assertThat(rendered).isEqualTo("2026-11-21 14:35:12 / 3");
    }

    @Test
    @DisplayName("未提供的占位符原样保留；getMessage 每次调用时按当前 data 渲染")
    void keepsMissingPlaceholdersAndRendersLazily() {
        BizException ex = BizException.of(ErrorCode.SYSTEM_PARAM_OUT_OF_RANGE).with("name", "支付时限");

        assertThat(ex.getMessage()).isEqualTo("支付时限需在 {range_text} 之间");
        ex.with("range_text", "1–120 分钟");
        assertThat(ex.getMessage()).isEqualTo("支付时限需在 1–120 分钟 之间");
    }

    @Test
    @DisplayName("getData 为只读视图")
    void dataIsReadOnly() {
        BizException ex = BizException.of(ErrorCode.CART_STOCK_LIMIT).with("max_quantity", 3);

        assertThatThrownBy(() -> ex.getData().put("x", 1)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("api.md 2.4 invalidField：40001 + 单个字段错误")
    void invalidFieldProducesParamInvalid() {
        BizException ex = BizException.invalidField("reason", FieldErrorItem.REQUIRED, "请选择售后原因");

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
        assertThat(ex.getFieldErrors()).containsExactly(new FieldErrorItem("reason", "REQUIRED", "请选择售后原因"));
        assertThat(ex.getData()).isEmpty();
        assertThat(ex.getMessage()).isEqualTo("参数校验失败");
    }

    @Test
    @DisplayName("invalidFields：多个字段；空列表不允许")
    void invalidFieldsRequiresAtLeastOne() {
        List<FieldErrorItem> errors = List.of(
                new FieldErrorItem("receiver_name", "LENGTH", "长度不符合要求"),
                new FieldErrorItem("district_code", "INVALID_REGION", "请选择所在地区"));

        assertThat(BizException.invalidFields(errors).getFieldErrors()).isEqualTo(errors);
        assertThatThrownBy(() -> BizException.invalidFields(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("40001 不带 data：with 抛 IllegalStateException")
    void paramInvalidRejectsData() {
        BizException ex = BizException.invalidField("reason", "REQUIRED", "请选择售后原因");

        assertThatThrownBy(() -> ex.with("x", 1)).isInstanceOf(IllegalStateException.class);
    }
}
