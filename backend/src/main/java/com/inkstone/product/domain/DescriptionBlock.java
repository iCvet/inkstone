package com.inkstone.product.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/**
 * 商品描述块（{@code prd_product.description} JSON 数组的元素）：文字块只有 {@code text}，图片块只有 {@code fileId}（用途
 * {@code DESCRIPTION_IMAGE}）。请求中缺失的内容保留为 null，由 {@link ProductFormRules#formatErrors} 报告。
 *
 * <p>库中形状与接口一致（api/product.md 4.1）：{@code {"type":"TEXT","text":"…"}} / {@code {"type":"IMAGE","file_id":12}}，空字段不写出；
 * 未知的 {@code type} 读取时报错，不当作文字块。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DescriptionBlock(
        DescriptionBlockType type,
        String text,
        @JsonProperty("file_id") Long fileId) {

    public DescriptionBlock {
        Objects.requireNonNull(type, "type");
    }

    public static DescriptionBlock text(String text) {
        return new DescriptionBlock(DescriptionBlockType.TEXT, text, null);
    }

    public static DescriptionBlock image(Long fileId) {
        return new DescriptionBlock(DescriptionBlockType.IMAGE, null, fileId);
    }

    @JsonIgnore
    public boolean isImage() {
        return type == DescriptionBlockType.IMAGE;
    }
}
