package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 取样步长与独占条件（api/system.md 4.4「解码资源」）。 */
class DecodePlanTest {

    @ParameterizedTest(name = "{0}x{1}，{2} 字节 / 像素 → 步长 {3}，独占 {4}")
    @CsvSource({
        // 4.4「典型图片」表
        "4000,3000,3,1,false",
        "8192,6144,3,2,true",
        "4000,4000,4,1,false",
        "1599,20000,4,1,true",
        "800,20000,8,1,true",
        "1599,20000,8,2,true",
        "1000,20000,8,2,true",
        // 像素数边界：1600 万整不独占、不取样；多一行则独占，并取样（宽度足够时）
        "4000,4001,3,2,true",
        // 宽度不足 1600：不取样
        "750,20000,3,1,false",
        "100,80,4,1,false",
        // 解码字节数边界：4096 × 2048 × 8 恰为 64 MiB，不独占
        "4096,2048,8,1,false",
        "4096,2049,8,1,true",
        // 1024 × 16384 × 8 恰为 128 MiB，不加大步长
        "1024,16384,8,1,true",
        "1024,16385,8,2,true"
    })
    @DisplayName("典型图片与边界")
    void typicalImages(int width, int height, int bytesPerPixel, int step, boolean isExclusive) {
        assertThat(DecodePlan.of(width, height, width, bytesPerPixel)).isEqualTo(new DecodePlan(step, isExclusive));
    }

    @ParameterizedTest
    @CsvSource({"1000,1", "20000,2"})
    @DisplayName("步长按显示方向的宽度限制，而不是存储的宽度")
    void stepRespectsDisplayWidth(int displayWidth, int step) {
        assertThat(DecodePlan.of(20_000, 1000, displayWidth, 3).step()).isEqualTo(step);
    }
}
