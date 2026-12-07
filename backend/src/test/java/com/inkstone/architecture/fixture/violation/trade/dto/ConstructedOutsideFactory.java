package com.inkstone.architecture.fixture.violation.trade.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;

/** 违规（6-13 规则 2）：@ViewShaped 结构被本类之外（同级嵌套类）直接调用构造器，绕过按视图的工厂。 */
public final class ConstructedOutsideFactory {

    private ConstructedOutsideFactory() {}

    @ViewShaped
    public record Detail(
            String orderNo,
            @JsonInclude(JsonInclude.Include.NON_NULL) String payNo) {

        public static Detail forBuyer(String orderNo) {
            return new Detail(orderNo, null);
        }
    }

    static final class Assembler {
        Detail build() {
            return new Detail("2026112114351201", "ZF1");
        }
    }
}
