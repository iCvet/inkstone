package com.inkstone.product.dto.merchant;

import com.inkstone.product.domain.DrainageType;
import com.inkstone.product.domain.ProductAttributes;
import com.inkstone.product.domain.StoneType;

/** 商品详情中的类目属性（API-071，与 4.1 {@code attributes} 同名）：不适用于该类目的属性为 null。 */
public record ProductAttributesView(
        StoneType stoneType,
        String stoneOtherName,
        String materialName,
        Integer lengthMm,
        Integer widthMm,
        Integer heightMm,
        Integer weightG,
        String shape,
        Boolean isBoxIncluded,
        DrainageType drainageType,
        Boolean isDrainPipeIncluded) {

    public static ProductAttributesView of(ProductAttributes attributes) {
        return new ProductAttributesView(
                attributes.stoneType(),
                attributes.stoneOtherName(),
                attributes.materialName(),
                attributes.lengthMm(),
                attributes.widthMm(),
                attributes.heightMm(),
                attributes.weightG(),
                attributes.shape(),
                attributes.isBoxIncluded(),
                attributes.drainageType(),
                attributes.isDrainPipeIncluded());
    }
}
