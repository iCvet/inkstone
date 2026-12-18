package com.inkstone.product.dto.merchant;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.product.domain.EditableScope;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.system.dto.FileRef;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 商品详情（API-071；API-072 / API-073 的响应同此结构）：4.1 {@code ProductForm} 的当前值，图片另返回文件对象，以及状态、可编辑范围、提示与
 * 可用操作。
 *
 * @param images 实物图文件对象，与 {@code image_file_ids} 同序、等长（按下标对应）；文件已找不到的位置为 null
 * @param video 视频文件对象；没有视频为 null
 * @param price 孤品价格（其唯一 SKU 的价格）；未填或标准品为 null
 * @param stockFixedNote 孤品「孤品库存固定为 1」；标准品为 null
 * @param topNotice 按状态的顶部提示：已锁定、在售、违规下架有提示，其余为 null
 */
public record MerchantProductDetail(
        Long productId,
        ProductType productType,
        ProductCategory category,
        String name,
        List<Long> imageFileIds,
        List<FileRef> images,
        Long videoFileId,
        FileRef video,
        ProductAttributesView attributes,
        List<DescriptionBlockView> description,
        Boolean isPhotoPledged,
        BigDecimal price,
        List<SpecView> specs,
        List<SkuView> skus,
        ProductStatus status,
        String statusLabel,
        SevenDayReturn sevenDayReturn,
        String stockFixedNote,
        EditableScope editableScope,
        String topNotice,
        String violationReason,
        OffsetDateTime violationAt,
        Boolean isEverOrdered,
        ProductActions actions,
        OffsetDateTime listedAt,
        OffsetDateTime updatedAt) {}
