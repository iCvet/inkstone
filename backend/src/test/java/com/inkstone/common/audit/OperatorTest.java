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
    @DisplayName("api/system.md 4.3 operator_name 从展示名快照还原为名称本身；SYSTEM 为 null")
    void extractsNames() {
        assertThat(Operator.nameOf(OperatorType.BUYER, "买家（砚友0001）")).isEqualTo("砚友0001");
        assertThat(Operator.nameOf(OperatorType.MERCHANT, "申请人（歙韵堂）")).isEqualTo("歙韵堂");
        assertThat(Operator.nameOf(OperatorType.MERCHANT, "墨石斋")).isEqualTo("墨石斋");
        assertThat(Operator.nameOf(OperatorType.OPS, "运营管理员（ops02）")).isEqualTo("ops02");
        assertThat(Operator.nameOf(OperatorType.SYSTEM, "系统")).isNull();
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
