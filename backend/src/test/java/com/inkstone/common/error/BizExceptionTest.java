package com.inkstone.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BizExceptionTest {

    @Test
    @DisplayName("无变量的错误码：文案即统一文案，data 为空")
    void messageWithoutPlaceholders() {
        BizException ex = new BizException(ErrorCode.DATA_CHANGED);

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DATA_CHANGED);
        assertThat(ex.getMessage()).isEqualTo("数据已变化，请刷新后重试");
        assertThat(ex.getData()).isEmpty();
    }

    @Test
    @DisplayName("文案变量按出现顺序绑定参数并替换（api.md 2.1）")
    void bindsAndRendersPlaceholdersInOrder() {
        Map<String, Object> values = MessageTemplate.bind("库存不足，当前仅剩 {available} 件，价格 {current_price}", 3, "6900.00");

        assertThat(values).containsExactly(Map.entry("available", 3), Map.entry("current_price", "6900.00"));
        assertThat(MessageTemplate.render("库存不足，当前仅剩 {available} 件，价格 {current_price}", values))
                .isEqualTo("库存不足，当前仅剩 3 件，价格 6900.00");
    }

    @Test
    @DisplayName("参数不足时未绑定的占位符原样保留")
    void keepsUnboundPlaceholders() {
        Map<String, Object> values = MessageTemplate.bind("{a} 与 {b}", "x");

        assertThat(MessageTemplate.render("{a} 与 {b}", values)).isEqualTo("x 与 {b}");
    }

    @Test
    @DisplayName("通用错误码码值与 HTTP 状态唯一且与 api.md 2.2 一致")
    void commonCodesAreUnique() {
        assertThat(ErrorCode.values()).extracting(ErrorCode::getCode).doesNotHaveDuplicates();
        assertThat(ErrorCode.PARAM_INVALID.getCode()).isEqualTo(40001);
        assertThat(ErrorCode.PARAM_INVALID.getHttpStatus().value()).isEqualTo(400);
        assertThat(ErrorCode.SYSTEM_ERROR.getCode()).isEqualTo(50000);
        assertThat(ErrorCode.SYSTEM_ERROR.getHttpStatus().value()).isEqualTo(500);
        assertThat(ErrorCode.FILE_TOO_LARGE.getHttpStatus().value()).isEqualTo(413);
    }
}
