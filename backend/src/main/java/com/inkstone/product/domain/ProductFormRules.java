package com.inkstone.product.domain;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.text.CodePoints;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 商品编辑内容的规则（api/product.md 4.1）：保存时的格式检查（不能由请求 DTO 的注解表达的部分）与上架必填检查（REQ-008 规则 2、
 * 异常「列出所有缺失的字段名」）。
 */
public final class ProductFormRules {

    /** 实物图上限（4.1）。 */
    public static final int MAX_IMAGES = 15;

    /** 孤品上架所需的最少实物图（REQ-008 规则 2、AC2）。 */
    public static final int MIN_UNIQUE_IMAGES = 3;

    static final int MAX_DESCRIPTION_IMAGES = 20;
    static final int MAX_DESCRIPTION_TEXT = 5000;

    static final String DESCRIPTION = "description";
    static final String IMAGE_FILE_IDS = "image_file_ids";
    static final String STONE_TYPE = "attributes.stone_type";
    static final String LENGTH_MM = "attributes.length_mm";
    static final String WIDTH_MM = "attributes.width_mm";
    static final String HEIGHT_MM = "attributes.height_mm";
    static final String IS_PHOTO_PLEDGED = "is_photo_pledged";
    static final String PRICE = "price";

    /**
     * 非草稿商品在库中必须具备的字段（{@code ck_prd_product_complete}、{@code ck_prd_product_pledge}；孤品价格存于其唯一 SKU，
     * 已有 SKU 的商品不能把价格清空）：已下架、违规下架的商品保存时只校验格式，但不能缺这几项。
     */
    private static final Set<String> STORED_FIELDS =
            Set.of("category", "name", LENGTH_MM, WIDTH_MM, HEIGHT_MM, IS_PHOTO_PLEDGED, PRICE);

    private ProductFormRules() {}

    /**
     * 保存时的格式问题（40001 {@code errors[]}），按字段顺序：实物图不重复；石种属于所选类目（database.md 5.3）；描述块内容齐全、
     * 文字合计 ≤ 5000 字、配图 ≤ 20 张。
     */
    public static List<FieldErrorItem> formatErrors(ProductContent content) {
        List<FieldErrorItem> errors = new ArrayList<>();
        if (new HashSet<>(content.imageFileIds()).size()
                != content.imageFileIds().size()) {
            errors.add(new FieldErrorItem(IMAGE_FILE_IDS, FieldErrorItem.INVALID, "实物图不能重复"));
        }
        StoneType stoneType = content.attributes().stoneType();
        if (stoneType != null
                && ProductAttributes.usesStoneType(content.category())
                && !stoneType.isAllowedFor(content.category())) {
            errors.add(new FieldErrorItem(STONE_TYPE, FieldErrorItem.INVALID_ENUM, "该类目不能选择此石种"));
        }
        errors.addAll(descriptionErrors(content.description()));
        return errors;
    }

    /** 描述块的格式问题（API-074 单独使用）。 */
    public static List<FieldErrorItem> descriptionErrors(List<DescriptionBlock> description) {
        List<FieldErrorItem> errors = new ArrayList<>();
        int textLength = 0;
        int images = 0;
        for (int i = 0; i < description.size(); i++) {
            DescriptionBlock block = description.get(i);
            if (block.isImage()) {
                images++;
                if (block.fileId() == null) {
                    errors.add(required(DESCRIPTION + "[" + i + "].file_id"));
                }
            } else if (block.text() == null || block.text().isEmpty()) {
                errors.add(required(DESCRIPTION + "[" + i + "].text"));
            } else {
                textLength += CodePoints.length(block.text());
            }
        }
        if (textLength > MAX_DESCRIPTION_TEXT) {
            errors.add(new FieldErrorItem(DESCRIPTION, FieldErrorItem.LENGTH, "商品描述文字最多 5000 字"));
        }
        if (images > MAX_DESCRIPTION_IMAGES) {
            errors.add(new FieldErrorItem(DESCRIPTION, FieldErrorItem.INVALID, "商品描述配图最多 20 张"));
        }
        return errors;
    }

    /** 上架必填（4.1「上架必填」列，逐项检查、一次返回全部问题）；没有问题为空列表。 */
    public static List<ListingProblem> listingProblems(ProductType type, ProductContent content) {
        List<ListingProblem> problems = new ArrayList<>();
        ProductCategory category = content.category();
        ProductAttributes attributes = content.attributes();
        if (category == null) {
            problems.add(ListingProblem.required("category", "请选择类目"));
        }
        if (content.name() == null) {
            problems.add(ListingProblem.required("name", "请填写商品名称"));
        }
        if (type == ProductType.UNIQUE && content.imageFileIds().size() < MIN_UNIQUE_IMAGES) {
            problems.add(new ListingProblem(IMAGE_FILE_IDS, ListingProblem.MIN_COUNT, "孤品需上传至少 3 张实物图"));
        } else if (type == ProductType.STANDARD && content.imageFileIds().isEmpty()) {
            problems.add(new ListingProblem(IMAGE_FILE_IDS, ListingProblem.MIN_COUNT, "请上传至少 1 张商品图"));
        }
        if (ProductAttributes.usesStoneType(category)) {
            if (attributes.stoneType() == null) {
                problems.add(ListingProblem.required(STONE_TYPE, "请选择石种"));
            } else if (attributes.stoneType() == StoneType.OTHER && attributes.stoneOtherName() == null) {
                problems.add(ListingProblem.required("attributes.stone_other_name", "请填写石种名称"));
            }
        }
        if (category == ProductCategory.ORNAMENT && attributes.materialName() == null) {
            problems.add(ListingProblem.required("attributes.material_name", "请填写石材名称"));
        }
        firstMissingDimension(attributes).ifPresent(field -> problems.add(ListingProblem.required(field, "请填写尺寸")));
        if (type == ProductType.UNIQUE) {
            if (!content.isPhotoPledged()) {
                problems.add(ListingProblem.required(IS_PHOTO_PLEDGED, "请勾选「图片均为该件商品实物拍摄」承诺"));
            }
            if (content.price() == null) {
                problems.add(ListingProblem.required(PRICE, "请填写价格"));
            }
        }
        return problems;
    }

    /**
     * 按商品当前状态，保存（API-073）时必须满足的必填问题：在售——全部上架必填；已下架、违规下架——库中非草稿商品必须具备的字段；
     * 草稿——无。
     */
    public static List<ListingProblem> saveProblems(ProductType type, ProductStatus status, ProductContent content) {
        return switch (status) {
            case ON_SALE -> listingProblems(type, content);
            case OFF_SHELF, VIOLATION_OFF ->
                listingProblems(type, content).stream()
                        .filter(problem -> STORED_FIELDS.contains(problem.field()))
                        .toList();
            default -> List.of();
        };
    }

    /**
     * 尺寸在表单中是一项（PG-111）：长、宽、高任一缺失时只列 1 条问题，{@code field} 为第一个缺失的维度（按长、宽、高顺序，api/product.md
     * 4.1）。
     */
    private static Optional<String> firstMissingDimension(ProductAttributes attributes) {
        if (attributes.lengthMm() == null) {
            return Optional.of(LENGTH_MM);
        }
        if (attributes.widthMm() == null) {
            return Optional.of(WIDTH_MM);
        }
        return attributes.heightMm() == null ? Optional.of(HEIGHT_MM) : Optional.empty();
    }

    private static FieldErrorItem required(String field) {
        return new FieldErrorItem(field, FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
    }
}
