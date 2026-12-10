package com.inkstone.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperatorTest {

    @Test
    @DisplayName("ux-spec 6.17 展示名写法：买家（昵称）、申请人（店铺名）、店铺名、运营管理员（账号）、系统")
    void rendersDisplayNames() {
        assertThat(Operator.buyer(1, "砚友0001").displayName()).isEqualTo("买家（砚友0001）");
        assertThat(Operator.applicant(9, "歙韵堂").displayName()).isEqualTo("申请人（歙韵堂）");
        assertThat(Operator.merchant(1, "墨石斋").displayName()).isEqualTo("墨石斋");
        assertThat(Operator.ops(1, "admin").displayName()).isEqualTo("运营管理员（admin）");
        assertThat(Operator.system().displayName()).isEqualTo("系统");
        assertThat(Operator.applicant(9, "歙韵堂").type()).isEqualTo(OperatorType.MERCHANT);
        assertThat(Operator.system().id()).isNull();
    }

    @Test
    @DisplayName("database.md 4.48 取回名称本身：BUYER / OPS 去一层前后缀；MERCHANT 仅申请类动作去「申请人（…）」；SYSTEM 为 null")
    void extractsNames() {
        assertThat(nameOf(Operator.buyer(1, "砚友0001"), OperationAction.AFTERSALE_APPLY))
                .isEqualTo("砚友0001");
        assertThat(nameOf(Operator.applicant(9, "歙韵堂"), OperationAction.APPLICATION_SUBMIT))
                .isEqualTo("歙韵堂");
        assertThat(nameOf(Operator.applicant(9, "歙韵堂"), OperationAction.APPLICATION_WITHDRAW))
                .isEqualTo("歙韵堂");
        assertThat(nameOf(Operator.merchant(1, "墨石斋"), OperationAction.SHIPMENT_CREATE))
                .isEqualTo("墨石斋");
        assertThat(nameOf(Operator.ops(2, "ops02"), OperationAction.SHOP_FREEZE))
                .isEqualTo("ops02");
        assertThat(nameOf(Operator.system(), OperationAction.ORDER_TIMEOUT_CANCEL))
                .isNull();
    }

    @Test
    @DisplayName("database.md 4.48 按动作判定、不按名称文字：店铺名形如「申请人（x）」原样取回；名称含固定字样时只去一层")
    void doesNotGuessFromText() {
        assertThat(nameOf(Operator.merchant(1, "申请人（x）"), OperationAction.SHIPMENT_CREATE))
                .isEqualTo("申请人（x）");
        assertThat(nameOf(Operator.buyer(1, "买家（x）"), OperationAction.AFTERSALE_APPLY))
                .isEqualTo("买家（x）");
        assertThat(nameOf(Operator.ops(1, "运营管理员（y）"), OperationAction.SHOP_FREEZE))
                .isEqualTo("运营管理员（y）");
        assertThat(nameOf(Operator.applicant(9, "申请人（z）"), OperationAction.APPLICATION_SUBMIT))
                .isEqualTo("申请人（z）");
    }

    @Test
    @DisplayName("database.md 4.48 展示名按码点不超过 50（operator_name VARCHAR(50)），超长构造即失败")
    void displayNameLengthLimited() {
        assertThat(Operator.merchant(1, "砚".repeat(50)).displayName()).hasSize(50);
        assertThat(Operator.buyer(1, "砚".repeat(46)).displayName()).hasSize(50);
        assertThat(Operator.merchant(1, "😀".repeat(50)).displayName()).isNotNull();
        assertThatThrownBy(() -> Operator.merchant(1, "砚".repeat(51))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Operator.buyer(1, "砚".repeat(47))).isInstanceOf(IllegalArgumentException.class);
    }

    private static String nameOf(Operator operator, OperationAction action) {
        return Operator.nameOf(operator.type(), action, operator.displayName());
    }

    @Test
    @DisplayName("database.md 4.48 非 SYSTEM 必须有账号 ID、SYSTEM 不带账号 ID；名称不能为空")
    void validatesOperator() {
        assertThatThrownBy(() -> new Operator(OperatorType.OPS, null, "运营管理员（admin）"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Operator(OperatorType.SYSTEM, 1L, "系统"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Operator.buyer(1, " ")).isInstanceOf(IllegalArgumentException.class);
    }
}
