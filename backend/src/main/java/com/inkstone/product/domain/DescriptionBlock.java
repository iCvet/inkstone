package com.inkstone.product.domain;

import java.util.Objects;

/**
 * 商品描述块（{@code prd_product.description} JSON 数组的元素）：文字块只有 {@code text}，图片块只有 {@code fileId}（用途
 * {@code DESCRIPTION_IMAGE}）。请求中缺失的内容保留为 null，由 {@link ProductFormRules#formatErrors} 报告。
 */
public record DescriptionBlock(DescriptionBlockType type, String text, Long fileId) {

    public DescriptionBlock {
        Objects.requireNonNull(type, "type");
    }

    public static DescriptionBlock text(String text) {
        return new DescriptionBlock(DescriptionBlockType.TEXT, text, null);
    }

    public static DescriptionBlock image(Long fileId) {
        return new DescriptionBlock(DescriptionBlockType.IMAGE, null, fileId);
    }

    public boolean isImage() {
        return type == DescriptionBlockType.IMAGE;
    }
}
