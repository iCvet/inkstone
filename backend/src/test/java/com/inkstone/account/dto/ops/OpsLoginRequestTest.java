package com.inkstone.account.dto.ops;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpsLoginRequestTest {

    @Test
    @DisplayName("coding-standards 4.2 toString 不含密码与账号名原文（误把密码填进账号框也不进日志），只给账号名长度")
    void toStringMasked() {
        assertThat(new OpsLoginRequest("it-ops-Pass#1", "it-ops-Pass#2").toString())
                .isEqualTo("OpsLoginRequest[username=(13 chars), password=[REDACTED]]");
        assertThat(new OpsLoginRequest("😀砚", null).toString())
                .isEqualTo("OpsLoginRequest[username=(2 chars), password=null]");
        assertThat(new OpsLoginRequest(null, null).toString())
                .isEqualTo("OpsLoginRequest[username=null, password=null]");
    }
}
