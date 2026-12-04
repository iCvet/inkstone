package com.inkstone;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.TimeZone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InkstoneApplicationTest {

    @Test
    @DisplayName("NFR-018 启动时把 JVM 默认时区固定为 Asia/Shanghai")
    void fixesDefaultTimeZoneToBeijing() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));

            InkstoneApplication.useBeijingAsDefaultTimeZone();

            assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Shanghai");
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("NFR-018 测试 JVM 的默认时区与生产一致（surefire / failsafe -Duser.timezone）")
    void testJvmRunsInBeijingTime() {
        assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Shanghai");
    }
}
