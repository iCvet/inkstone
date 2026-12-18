package com.inkstone.product.dto.merchant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.product.domain.DescriptionBlockType;
import com.inkstone.system.dto.FileRef;
import java.util.Optional;

/**
 * 商品描述块（API-071 / API-074 响应）：文字块 {@code {type, text}}；图片块 {@code {type, file_id, image}}，{@code image} 为文件对象，文件已不
 * 存在时为 null。
 */
@ViewShaped
public record DescriptionBlockView(
        DescriptionBlockType type,
        @JsonInclude(JsonInclude.Include.NON_NULL) String text,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long fileId,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<FileRef> image) {

    public static DescriptionBlockView text(String text) {
        return new DescriptionBlockView(DescriptionBlockType.TEXT, text, null, null);
    }

    public static DescriptionBlockView image(Long fileId, FileRef image) {
        return new DescriptionBlockView(DescriptionBlockType.IMAGE, null, fileId, Optional.ofNullable(image));
    }
}
