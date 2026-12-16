package com.inkstone.system.service;

/**
 * 一张 jpg / png 的取样步长与是否独占解码名额（api/system.md 4.4「解码资源」）。解码结果在堆内，渐进式 JPEG 的系数缓存在堆外且与取样无关，
 * 两者都要限制，否则几张图就能越过容器的内存上限（architecture.md 7.2、13.22）。
 *
 * @param step 隔行隔列取样的步长，1 为不取样
 * @param isExclusive 是否独占全部解码名额
 */
record DecodePlan(int step, boolean isExclusive) {

    /** 取样的目标像素数；像素数超过它时独占，限制堆外的系数缓存。 */
    private static final long SAMPLED_PIXELS = 16_000_000;

    /** 取样后的显示宽度不低于大缩略图的宽度，否则长条图的缩略图会发虚。 */
    private static final int MIN_SAMPLED_WIDTH = 800;

    private static final long EXCLUSIVE_BYTES = 64L * 1024 * 1024;
    private static final long MAX_BYTES = 128L * 1024 * 1024;

    /**
     * @param width 文件中存储的宽（未应用方向）
     * @param height 文件中存储的高
     * @param displayWidth 按显示方向的宽
     * @param bytesPerPixel 解码器输出的每像素字节数
     */
    static DecodePlan of(int width, int height, int displayWidth, int bytesPerPixel) {
        long pixels = (long) width * height;
        int step = (int) Math.ceil(Math.sqrt((double) pixels / SAMPLED_PIXELS));
        step = Math.max(1, Math.min(step, displayWidth / MIN_SAMPLED_WIDTH));
        // 只有宽 800～1599 且很长的 16 位 png 会走到这里：宁可缩略图略虚，也不拒绝上传
        while (decodedBytes(width, height, step, bytesPerPixel) > MAX_BYTES) {
            step++;
        }
        boolean isExclusive =
                pixels > SAMPLED_PIXELS || decodedBytes(width, height, step, bytesPerPixel) > EXCLUSIVE_BYTES;
        return new DecodePlan(step, isExclusive);
    }

    private static long decodedBytes(int width, int height, int step, int bytesPerPixel) {
        return (long) Math.ceilDiv(width, step) * Math.ceilDiv(height, step) * bytesPerPixel;
    }
}
