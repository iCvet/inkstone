package com.inkstone.system.domain;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 上传处理子进程的结论，以一行文本传给主进程：状态与 4 个整数，不适用的项为 0。子进程处理的是不可信内容，因此主进程用 {@link #parse}
 * 检查格式与取值范围，不符合即视为没有结果。
 *
 * @param width 按显示方向的宽，{@code height} 同；{@code CORRUPTED} 时为 0
 * @param durationSec 视频时长（秒）；图片为 0
 * @param suggestedSidePx {@code TOO_LARGE} 时建议的长边像素
 */
public record MediaResult(Status status, int width, int height, int durationSec, int suggestedSidePx) {

    /** 堆溢出时的退出码，与 {@code -XX:+ExitOnOutOfMemoryError} 相同。 */
    public static final int EXIT_OUT_OF_MEMORY = 3;

    /** {@link #toLine()} 不超过此长度。 */
    public static final int MAX_LINE_LENGTH = 64;

    private static final String NUMBER = " (\\d{1,10})";
    private static final Pattern LINE = Pattern.compile("(OK|CORRUPTED|TOO_LARGE)" + NUMBER + NUMBER + NUMBER + NUMBER);

    /** mp4 的画面宽高为 16.16 定点数，四舍五入后最大为 65536。 */
    private static final int MAX_VIDEO_SIDE_PX = 65_536;

    public enum Status {
        OK,
        /** 已损坏、无法识别或不接受的内容（26008）。 */
        CORRUPTED,
        /** 图片尺寸超过解码上限（26009）。 */
        TOO_LARGE
    }

    public static MediaResult ok(MediaInfo media) {
        int durationSec = media.durationSec() == null ? 0 : media.durationSec();
        return new MediaResult(Status.OK, media.width(), media.height(), durationSec, 0);
    }

    public static MediaResult corrupted() {
        return new MediaResult(Status.CORRUPTED, 0, 0, 0, 0);
    }

    public static MediaResult tooLarge(int width, int height, int suggestedSidePx) {
        return new MediaResult(Status.TOO_LARGE, width, height, 0, suggestedSidePx);
    }

    public MediaInfo media() {
        return new MediaInfo(width, height, durationSec == 0 ? null : durationSec);
    }

    public String toLine() {
        return "%s %d %d %d %d".formatted(status, width, height, durationSec, suggestedSidePx);
    }

    /** @param type 上传内容的格式，决定合理的取值范围 */
    public static Optional<MediaResult> parse(String line, FileType type) {
        Matcher matcher = LINE.matcher(line);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int[] numbers = new int[4];
        for (int i = 0; i < numbers.length; i++) {
            long number = Long.parseLong(matcher.group(i + 2));
            if (number > Integer.MAX_VALUE) {
                return Optional.empty();
            }
            numbers[i] = (int) number;
        }
        MediaResult result =
                new MediaResult(Status.valueOf(matcher.group(1)), numbers[0], numbers[1], numbers[2], numbers[3]);
        return Optional.of(result).filter(r -> r.isPlausible(type));
    }

    private boolean isPlausible(FileType type) {
        boolean isVideo = type == FileType.MP4;
        int maxSide = isVideo ? MAX_VIDEO_SIDE_PX : FileUploadRule.MAX_IMAGE_SIDE_PX;
        return switch (status) {
            case OK ->
                isWithin(width, maxSide)
                        && isWithin(height, maxSide)
                        && isVideo == durationSec > 0
                        && suggestedSidePx == 0;
            case CORRUPTED -> equals(corrupted());
            // 宽高是文件中声明的值，可以任意大
            case TOO_LARGE ->
                !isVideo && width > 0 && height > 0 && durationSec == 0 && isWithin(suggestedSidePx, maxSide);
        };
    }

    private static boolean isWithin(int value, int max) {
        return value >= 1 && value <= max;
    }
}
