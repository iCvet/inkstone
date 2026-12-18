package com.inkstone.product.domain;

import com.inkstone.common.dict.ProductCategory;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 商品编辑内容（api/product.md 4.1 {@code ProductForm} 去掉商品类型与标准品规格）：保存请求与库中当前值都转成本结构，供格式检查与
 * 上架必填检查共用。
 *
 * @param imageFileIds 实物图，顺序即展示顺序，第 1 张为主图
 * @param price 孤品价格；未填为 null
 */
public record ProductContent(
        ProductCategory category,
        String name,
        List<Long> imageFileIds,
        Long videoFileId,
        ProductAttributes attributes,
        List<DescriptionBlock> description,
        boolean isPhotoPledged,
        BigDecimal price) {

    public ProductContent {
        imageFileIds = List.copyOf(imageFileIds);
        Objects.requireNonNull(attributes, "attributes");
        description = List.copyOf(description);
    }

    /** 按类目只保留适用属性后的内容（保存时写库的值）。 */
    public ProductContent normalized() {
        return new ProductContent(
                category,
                name,
                imageFileIds,
                videoFileId,
                attributes.forCategory(category),
                description,
                isPhotoPledged,
                price);
    }

    /** 描述中图片块引用的文件，按出现顺序。 */
    public List<Long> descriptionImageFileIds() {
        return descriptionImageFileIds(description);
    }

    public static List<Long> descriptionImageFileIds(List<DescriptionBlock> description) {
        return description.stream()
                .filter(DescriptionBlock::isImage)
                .map(DescriptionBlock::fileId)
                .toList();
    }
}
