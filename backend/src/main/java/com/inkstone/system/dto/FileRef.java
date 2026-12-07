package com.inkstone.system.dto;

import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.FileVisibility;

/**
 * 文件对象（api/system.md 4.1）：所有返回图片、视频、凭证、资质的接口使用。私有文件的 {@code url} / {@code thumb_url} 为带签名的地址。
 *
 * @param thumbUrl 图片 800px 宽缩略图；视频为 null
 * @param thumbSmallUrl 图片 400px 宽缩略图；视频为 null
 * @param width 像素宽度，未知为 null
 * @param height 像素高度，未知为 null
 * @param durationSec 视频时长（秒）；图片为 null
 */
public record FileRef(
        Long fileId,
        FilePurpose purpose,
        FileVisibility visibility,
        String url,
        String thumbUrl,
        String thumbSmallUrl,
        String mimeType,
        long sizeBytes,
        Integer width,
        Integer height,
        Integer durationSec) {

    /** 列表与卡片使用的精简形式。 */
    public FileBrief brief() {
        return new FileBrief(fileId, url, thumbUrl, thumbSmallUrl);
    }
}
