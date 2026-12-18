package com.inkstone.product.dto.merchant;

import com.inkstone.common.text.CodePointLength;
import com.inkstone.product.domain.DrainageType;
import com.inkstone.product.domain.StoneType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 类目属性（api/product.md 4.1 {@code attributes}），API-072 / API-073 共用的请求子结构。只校验格式；不适用于所选类目的属性由服务端置空，
 * 石种是否属于所选类目由 service 校验。
 */
public record ProductAttributesInput(
        StoneType stoneType,
        @CodePointLength(max = 10) String stoneOtherName,
        @CodePointLength(max = 20) String materialName,

        @Min(value = 1, message = SIZE_MESSAGE) @Max(value = 2000, message = SIZE_MESSAGE)
        Integer lengthMm,

        @Min(value = 1, message = SIZE_MESSAGE) @Max(value = 2000, message = SIZE_MESSAGE)
        Integer widthMm,

        @Min(value = 1, message = SIZE_MESSAGE) @Max(value = 2000, message = SIZE_MESSAGE)
        Integer heightMm,

        @Min(value = 1, message = WEIGHT_MESSAGE) @Max(value = 999_999, message = WEIGHT_MESSAGE)
        Integer weightG,

        @CodePointLength(max = 20) String shape,
        Boolean isBoxIncluded,
        DrainageType drainageType,
        Boolean isDrainPipeIncluded) {

    static final String SIZE_MESSAGE = "尺寸需为 1–2000 的整数（毫米）";
    static final String WEIGHT_MESSAGE = "重量需为正整数（克）";
}
