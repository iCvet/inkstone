package com.inkstone.product.dto.merchant;

import com.inkstone.product.domain.DescriptionBlockType;
import jakarta.validation.constraints.NotNull;

/**
 * 商品描述块（api/product.md 4.1 {@code description[]}），API-072～074 共用的请求子结构：{@code TEXT} 块填 {@code text}，{@code IMAGE}
 * 块填 {@code file_id}（用途 {@code DESCRIPTION_IMAGE}），另一项忽略。内容是否齐全、文字合计与配图张数由 service 校验。
 */
public record DescriptionBlockInput(@NotNull DescriptionBlockType type, String text, Long fileId) {}
