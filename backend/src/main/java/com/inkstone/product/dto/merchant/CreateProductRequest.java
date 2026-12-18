package com.inkstone.product.dto.merchant;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.text.CodePointLength;
import com.inkstone.product.domain.ProductType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * API-072 新建商品（保存为草稿）请求：4.1 {@code ProductForm}，{@code product_type} 必填，其余可缺省，只校验已填字段的格式。孤品库存固定
 * 为 1，不接受库存参数；标准品的 {@code specs} / {@code skus} 由 S2 实现。
 */
public record CreateProductRequest(
        @NotNull ProductType productType,
        ProductCategory category,
        @CodePointLength(min = 2, max = 60) String name,
        @Size(max = 15, message = IMAGE_LIMIT_MESSAGE) List<@NotNull Long> imageFileIds,
        Long videoFileId,
        @Valid ProductAttributesInput attributes,
        List<@NotNull @Valid DescriptionBlockInput> description,
        Boolean isPhotoPledged,

        @MoneyInput
        @DecimalMin(value = "0.01", message = PRICE_MESSAGE)
        @DecimalMax(value = "999999.99", message = PRICE_MESSAGE)
        BigDecimal price)
        implements ProductFormRequest {

    static final String IMAGE_LIMIT_MESSAGE = "实物图最多 15 张";
    static final String PRICE_MESSAGE = "价格需在 0.01–999,999.99 元之间，最多两位小数";
}
