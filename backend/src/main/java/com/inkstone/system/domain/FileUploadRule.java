package com.inkstone.system.domain;

import com.inkstone.common.audit.OperatorType;
import java.util.List;
import java.util.Set;

/**
 * 一种用途的上传规则（api/system.md 4.2）。张数上限由引用文件的业务接口校验，不在这里。
 *
 * @param clients 允许上传的端
 * @param types 允许的格式，按错误提示中的顺序
 * @param maxMb 大小上限（MB）
 * @param minSidePx 图片短边下限（像素）；0 = 不限制
 * @param isSquare 图片是否必须为正方形
 */
public record FileUploadRule(
        Set<OperatorType> clients,
        List<FileType> types,
        int maxMb,
        int minSidePx,
        boolean isSquare,
        FileVisibility visibility) {

    /** 视频时长上限（REQ-008）。 */
    public static final int MAX_VIDEO_MINUTES = 3;

    /** 图片的边长上限，与用途无关（api/system.md 4.4「像素上限」）。解码按行缓冲，边长决定行缓冲大小。 */
    public static final int MAX_IMAGE_SIDE_PX = 20_000;

    private static final List<FileType> JPG_PNG = List.of(FileType.JPEG, FileType.PNG);
    private static final List<FileType> JPG_PNG_WEBP = List.of(FileType.JPEG, FileType.PNG, FileType.WEBP);
    private static final Set<OperatorType> MERCHANT = Set.of(OperatorType.MERCHANT);

    public static FileUploadRule of(FilePurpose purpose) {
        return switch (purpose) {
            case PRODUCT_IMAGE, ARCHIVE_IMAGE ->
                new FileUploadRule(MERCHANT, JPG_PNG_WEBP, 10, 800, false, FileVisibility.PUBLIC);
            case DESCRIPTION_IMAGE -> new FileUploadRule(MERCHANT, JPG_PNG_WEBP, 10, 0, false, FileVisibility.PUBLIC);
            case REFERENCE_IMAGE -> new FileUploadRule(MERCHANT, JPG_PNG_WEBP, 10, 0, false, FileVisibility.PRIVATE);
            case PRODUCT_VIDEO ->
                new FileUploadRule(MERCHANT, List.of(FileType.MP4), 100, 0, false, FileVisibility.PUBLIC);
            case SHOP_LOGO -> new FileUploadRule(MERCHANT, JPG_PNG, 2, 200, true, FileVisibility.PUBLIC);
            case QUALIFICATION, WORKS_IMAGE, REJECT_EVIDENCE ->
                new FileUploadRule(MERCHANT, JPG_PNG, 10, 0, false, FileVisibility.PRIVATE);
            case CS_IMAGE ->
                new FileUploadRule(
                        Set.of(OperatorType.BUYER, OperatorType.MERCHANT),
                        JPG_PNG,
                        5,
                        0,
                        false,
                        FileVisibility.PRIVATE);
            case AFTERSALE_EVIDENCE ->
                new FileUploadRule(Set.of(OperatorType.BUYER), JPG_PNG, 10, 0, false, FileVisibility.PRIVATE);
            case KNOWLEDGE_IMAGE ->
                new FileUploadRule(Set.of(OperatorType.OPS), JPG_PNG_WEBP, 10, 0, false, FileVisibility.PUBLIC);
        };
    }

    public long maxBytes() {
        return maxMb * 1024L * 1024L;
    }

    /** 错误提示中的「图片」/「视频」。 */
    public String kindName() {
        return types.contains(FileType.MP4) ? "视频" : "图片";
    }
}
