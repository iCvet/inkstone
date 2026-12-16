package com.inkstone.system.domain;

/**
 * 从文件内容读出的尺寸与时长。
 *
 * @param width 按显示方向的宽（EXIF 方向、视频旋转之后），{@code height} 同
 * @param durationSec 视频时长（秒，不足 1 秒进位）；图片为 null
 */
public record MediaInfo(int width, int height, Integer durationSec) {}
