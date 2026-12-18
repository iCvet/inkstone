package com.inkstone.product.dto.merchant;

import java.time.OffsetDateTime;
import java.util.List;

/** API-074 响应。 */
public record ProductDescriptionResponse(
        Long productId, List<DescriptionBlockView> description, OffsetDateTime updatedAt) {}
