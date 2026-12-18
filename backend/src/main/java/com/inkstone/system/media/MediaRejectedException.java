package com.inkstone.system.media;

import com.inkstone.system.domain.MediaResult;
import java.io.IOException;

/** 上传内容不可用：损坏、不接受的种类或尺寸过大，详见 {@link #result()}。 */
final class MediaRejectedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient MediaResult result;

    private MediaRejectedException(MediaResult result, Throwable cause) {
        super(result.toLine(), cause);
        this.result = result;
    }

    static MediaRejectedException corrupted(Throwable cause) {
        return new MediaRejectedException(MediaResult.corrupted(), cause);
    }

    /** @param reason 只用于子进程输出的诊断信息 */
    static MediaRejectedException corrupted(String reason) {
        return corrupted(new IOException(reason));
    }

    static MediaRejectedException tooLarge(int width, int height, int suggestedSidePx) {
        return new MediaRejectedException(MediaResult.tooLarge(width, height, suggestedSidePx), null);
    }

    MediaResult result() {
        return result;
    }
}
