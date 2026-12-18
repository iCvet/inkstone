package com.inkstone.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.common.error.FieldErrorItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 商品编辑内容的格式检查与上架必填（api/product.md 4.1，REQ-008 规则 2、AC2）。 */
class ProductFormRulesTest {

    private static final ProductAttributes INKSTONE_ATTRIBUTES =
            new ProductAttributes(StoneType.DUAN, null, null, 210, 150, 32, 1250, "随形", true, null, null);

    @Test
    @DisplayName("完整的砚台孤品没有任何问题")
    void completeUniqueInkstone() {
        assertThat(ProductFormRules.formatErrors(complete())).isEmpty();
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, complete()))
                .isEmpty();
    }

    @Test
    @DisplayName("REQ-008-AC2 孤品只有 2 张实物图 → MIN_COUNT「孤品需上传至少 3 张实物图」；标准品至少 1 张")
    void minimumImages() {
        ProductContent twoImages = withImages(List.of(1L, 2L));
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, twoImages))
                .containsExactly(new ListingProblem("image_file_ids", "MIN_COUNT", "孤品需上传至少 3 张实物图"));
        assertThat(ProductFormRules.listingProblems(ProductType.STANDARD, withImages(List.of())))
                .containsExactly(new ListingProblem("image_file_ids", "MIN_COUNT", "请上传至少 1 张商品图"));
    }

    @Test
    @DisplayName("全部缺失：一次列出全部问题，按 4.1 字段顺序（尺寸只列 1 条）；未选类目时不检查类目属性")
    void everythingMissing() {
        ProductContent empty =
                new ProductContent(null, null, List.of(), null, ProductAttributes.EMPTY, List.of(), false, null);
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, empty))
                .extracting(ListingProblem::field, ListingProblem::code, ListingProblem::message)
                .containsExactly(
                        tuple("category", "REQUIRED", "请选择类目"),
                        tuple("name", "REQUIRED", "请填写商品名称"),
                        tuple("image_file_ids", "MIN_COUNT", "孤品需上传至少 3 张实物图"),
                        tuple("attributes.length_mm", "REQUIRED", "请填写尺寸"),
                        tuple("is_photo_pledged", "REQUIRED", "请勾选「图片均为该件商品实物拍摄」承诺"),
                        tuple("price", "REQUIRED", "请填写价格"));
    }

    @Test
    @DisplayName("尺寸是一个表单项：长宽高任一缺失只列 1 条「请填写尺寸」，field 为第一个缺失的维度（长、宽、高顺序）")
    void missingDimensionsReportOnce() {
        assertThat(dimensionProblems(210, null, null))
                .containsExactly(new ListingProblem("attributes.width_mm", "REQUIRED", "请填写尺寸"));
        assertThat(dimensionProblems(210, 150, null))
                .containsExactly(new ListingProblem("attributes.height_mm", "REQUIRED", "请填写尺寸"));
        assertThat(dimensionProblems(null, 150, null))
                .containsExactly(new ListingProblem("attributes.length_mm", "REQUIRED", "请填写尺寸"));
        assertThat(dimensionProblems(210, 150, 32)).isEmpty();
    }

    private static List<ListingProblem> dimensionProblems(Integer length, Integer width, Integer height) {
        ProductAttributes attributes =
                new ProductAttributes(StoneType.DUAN, null, null, length, width, height, null, null, null, null, null);
        return ProductFormRules.listingProblems(ProductType.UNIQUE, with(ProductCategory.INKSTONE, attributes));
    }

    @Test
    @DisplayName("类目属性必填：砚台 / 石茶盘要石种，选「其他」要名称；案头摆件要石材名称")
    void categoryAttributes() {
        ProductAttributes noStone = new ProductAttributes(null, null, null, 210, 150, 32, null, null, null, null, null);
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, with(ProductCategory.TEA_TRAY, noStone)))
                .containsExactly(new ListingProblem("attributes.stone_type", "REQUIRED", "请选择石种"));
        ProductAttributes other =
                new ProductAttributes(StoneType.OTHER, null, null, 210, 150, 32, null, null, null, null, null);
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, with(ProductCategory.INKSTONE, other)))
                .containsExactly(new ListingProblem("attributes.stone_other_name", "REQUIRED", "请填写石种名称"));
        assertThat(ProductFormRules.listingProblems(ProductType.UNIQUE, with(ProductCategory.ORNAMENT, noStone)))
                .containsExactly(new ListingProblem("attributes.material_name", "REQUIRED", "请填写石材名称"));
    }

    @Test
    @DisplayName("标准品不检查实物承诺与孤品价格")
    void standardSkipsUniqueOnlyFields() {
        ProductContent content = new ProductContent(
                ProductCategory.INKSTONE, "素面淌池砚", List.of(1L), null, INKSTONE_ATTRIBUTES, List.of(), false, null);
        assertThat(ProductFormRules.listingProblems(ProductType.STANDARD, content))
                .isEmpty();
    }

    @Test
    @DisplayName("保存时的必填：在售 = 全部上架必填；已下架 / 违规下架 = 非草稿必须具备的字段；草稿无")
    void saveProblemsByStatus() {
        ProductContent missing = new ProductContent(
                ProductCategory.INKSTONE, null, List.of(1L), null, INKSTONE_ATTRIBUTES, List.of(), true, null);
        assertThat(ProductFormRules.saveProblems(ProductType.UNIQUE, ProductStatus.ON_SALE, missing))
                .extracting(ListingProblem::field)
                .containsExactly("name", "image_file_ids", "price");
        for (ProductStatus status : List.of(ProductStatus.OFF_SHELF, ProductStatus.VIOLATION_OFF)) {
            assertThat(ProductFormRules.saveProblems(ProductType.UNIQUE, status, missing))
                    .as("%s", status)
                    .extracting(ListingProblem::field)
                    .containsExactly("name", "price");
        }
        assertThat(ProductFormRules.saveProblems(ProductType.UNIQUE, ProductStatus.DRAFT, missing))
                .isEmpty();
    }

    @Test
    @DisplayName("格式：实物图重复；石种不属于所选类目 → INVALID_ENUM（案头摆件的石种只会被清空，不报错）")
    void formatErrors() {
        assertThat(ProductFormRules.formatErrors(withImages(List.of(1L, 2L, 1L))))
                .extracting(FieldErrorItem::field, FieldErrorItem::code)
                .containsExactly(tuple("image_file_ids", "INVALID"));
        ProductAttributes wujin =
                new ProductAttributes(StoneType.WUJIN, null, null, 210, 150, 32, null, null, null, null, null);
        assertThat(ProductFormRules.formatErrors(with(ProductCategory.INKSTONE, wujin)))
                .containsExactly(new FieldErrorItem("attributes.stone_type", "INVALID_ENUM", "该类目不能选择此石种"));
        assertThat(ProductFormRules.formatErrors(with(ProductCategory.TEA_TRAY, wujin)))
                .isEmpty();
        assertThat(ProductFormRules.formatErrors(with(ProductCategory.ORNAMENT, wujin)))
                .isEmpty();
    }

    @Test
    @DisplayName("描述：块内容缺失 → REQUIRED；文字合计按码点 ≤ 5000（扩展区汉字算 1 字）；配图 ≤ 20 张")
    void descriptionErrors() {
        assertThat(ProductFormRules.descriptionErrors(
                        List.of(DescriptionBlock.text(""), DescriptionBlock.image(null), DescriptionBlock.text(null))))
                .extracting(FieldErrorItem::field, FieldErrorItem::code)
                .containsExactly(
                        tuple("description[0].text", "REQUIRED"),
                        tuple("description[1].file_id", "REQUIRED"),
                        tuple("description[2].text", "REQUIRED"));

        String rare = "𪚥";
        assertThat(ProductFormRules.descriptionErrors(
                        List.of(DescriptionBlock.text(rare.repeat(2500)), DescriptionBlock.text("字".repeat(2500)))))
                .isEmpty();
        assertThat(ProductFormRules.descriptionErrors(
                        List.of(DescriptionBlock.text(rare.repeat(2500)), DescriptionBlock.text("字".repeat(2501)))))
                .containsExactly(new FieldErrorItem("description", "LENGTH", "商品描述文字最多 5000 字"));

        List<DescriptionBlock> images = new ArrayList<>();
        LongStream.rangeClosed(1, 20).forEach(id -> images.add(DescriptionBlock.image(id)));
        assertThat(ProductFormRules.descriptionErrors(images)).isEmpty();
        images.add(DescriptionBlock.image(21L));
        assertThat(ProductFormRules.descriptionErrors(images))
                .containsExactly(new FieldErrorItem("description", "INVALID", "商品描述配图最多 20 张"));
    }

    @Test
    @DisplayName("切换类目：只保留新类目适用的属性；石种不是「其他」时不保留其他名称；未选类目只保留尺寸与重量")
    void attributesForCategory() {
        ProductAttributes all =
                new ProductAttributes(StoneType.DUAN, "某石", "端石", 1, 2, 3, 4, "随形", true, DrainageType.DRAIN, false);
        assertThat(all.forCategory(ProductCategory.INKSTONE))
                .isEqualTo(new ProductAttributes(StoneType.DUAN, null, null, 1, 2, 3, 4, "随形", true, null, null));
        assertThat(all.forCategory(ProductCategory.TEA_TRAY))
                .isEqualTo(new ProductAttributes(
                        StoneType.DUAN, null, null, 1, 2, 3, 4, null, null, DrainageType.DRAIN, false));
        assertThat(all.forCategory(ProductCategory.ORNAMENT))
                .isEqualTo(new ProductAttributes(null, null, "端石", 1, 2, 3, 4, null, null, null, null));
        assertThat(all.forCategory(null))
                .isEqualTo(new ProductAttributes(null, null, null, 1, 2, 3, 4, null, null, null, null));
        ProductAttributes other =
                new ProductAttributes(StoneType.OTHER, "某石", null, 1, 2, 3, null, null, null, null, null);
        assertThat(other.forCategory(ProductCategory.INKSTONE).stoneOtherName()).isEqualTo("某石");
    }

    private static ProductContent complete() {
        return new ProductContent(
                ProductCategory.INKSTONE,
                "端溪麻子坑 蝠寿双全随形砚",
                List.of(1L, 2L, 3L, 4L, 5L),
                null,
                INKSTONE_ATTRIBUTES,
                List.of(DescriptionBlock.text("端溪麻子坑石")),
                true,
                new BigDecimal("6800.00"));
    }

    private static ProductContent withImages(List<Long> images) {
        ProductContent base = complete();
        return new ProductContent(
                base.category(), base.name(), images, null, base.attributes(), List.of(), true, base.price());
    }

    private static ProductContent with(ProductCategory category, ProductAttributes attributes) {
        ProductContent base = complete();
        return new ProductContent(
                category, base.name(), base.imageFileIds(), null, attributes, List.of(), true, base.price());
    }
}
