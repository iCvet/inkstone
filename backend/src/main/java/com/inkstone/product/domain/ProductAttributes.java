package com.inkstone.product.domain;

import com.inkstone.common.dict.ProductCategory;

/**
 * 类目属性（api/product.md 4.1 {@code attributes}，{@code prd_product} 同名列）。各属性的适用类目：石种与其他石种名称——砚台、石茶盘；
 * 石材名称——案头摆件；形制、是否配砚盒——砚台；出水方式、是否配排水管——石茶盘；尺寸、重量——全部类目。
 */
public record ProductAttributes(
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

    public static final ProductAttributes EMPTY =
            new ProductAttributes(null, null, null, null, null, null, null, null, null, null, null);

    /**
     * 只保留该类目适用的属性，其余置空（4.1「服务端按 category 只保留该类目适用的属性」、PG-111「原类目已填属性不保留」）；石种不是
     * {@code OTHER} 时不保留其他石种名称。未选类目时只保留尺寸与重量。
     */
    public ProductAttributes forCategory(ProductCategory category) {
        boolean stone = usesStoneType(category);
        boolean inkstone = category == ProductCategory.INKSTONE;
        boolean teaTray = category == ProductCategory.TEA_TRAY;
        StoneType keptStone = stone ? stoneType : null;
        return new ProductAttributes(
                keptStone,
                keptStone == StoneType.OTHER ? stoneOtherName : null,
                category == ProductCategory.ORNAMENT ? materialName : null,
                lengthMm,
                widthMm,
                heightMm,
                weightG,
                inkstone ? shape : null,
                inkstone ? isBoxIncluded : null,
                teaTray ? drainageType : null,
                teaTray ? isDrainPipeIncluded : null);
    }

    /** 该类目使用石种（砚台、石茶盘）。 */
    public static boolean usesStoneType(ProductCategory category) {
        return category == ProductCategory.INKSTONE || category == ProductCategory.TEA_TRAY;
    }
}
