package com.inkstone.product.dto.merchant;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.text.CodePointLength;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * API-073 保存编辑（整体更新）请求：4.1 {@code ProductForm}，不含 {@code product_type}（创建后不可改）。缺省的字段按「清空」处理；在售商品
 * 保存时另由 service 校验全部上架必填。
 */
public record SaveProductRequest(
        ProductCategory category,
        @CodePointLength(min = 2, max = 60) String name,

        @Size(max = 15, message = CreateProductRequest.IMAGE_LIMIT_MESSAGE)
        List<@NotNull Long> imageFileIds,

        Long videoFileId,
        @Valid ProductAttributesInput attributes,
        List<@NotNull @Valid DescriptionBlockInput> description,
        Boolean isPhotoPledged,

        @MoneyInput
        @DecimalMin(value = "0.01", message = CreateProductRequest.PRICE_MESSAGE)
        @DecimalMax(value = "999999.99", message = CreateProductRequest.PRICE_MESSAGE)
        BigDecimal price)
        implements ProductFormRequest {}
