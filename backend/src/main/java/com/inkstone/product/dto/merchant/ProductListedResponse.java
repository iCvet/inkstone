package com.inkstone.product.dto.merchant;

import com.inkstone.product.domain.ProductStatus;
import java.time.OffsetDateTime;

/** API-075 上架响应。 */
public record ProductListedResponse(Long productId, ProductStatus status, OffsetDateTime listedAt) {}
