package com.inkstone.product.dto.merchant;

import com.inkstone.product.domain.ProductStatus;

/** API-076 下架、API-077 删除的响应。 */
public record ProductStatusResponse(Long productId, ProductStatus status) {}
