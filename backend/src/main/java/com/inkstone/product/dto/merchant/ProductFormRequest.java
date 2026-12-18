package com.inkstone.product.dto.merchant;

import com.inkstone.common.dict.ProductCategory;
import java.math.BigDecimal;
import java.util.List;

/** API-072 / API-073 请求体共有的 {@code ProductForm} 字段（api/product.md 4.1），供 service 统一转换。 */
public interface ProductFormRequest {

    ProductCategory category();

    String name();

    List<Long> imageFileIds();

    Long videoFileId();

    ProductAttributesInput attributes();

    List<DescriptionBlockInput> description();

    Boolean isPhotoPledged();

    BigDecimal price();
}
