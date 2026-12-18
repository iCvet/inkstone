package com.inkstone.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.product.domain.Product;
import com.inkstone.product.domain.ProductAttributes;
import com.inkstone.product.domain.ProductContent;
import com.inkstone.product.domain.ProductMedia;
import com.inkstone.product.domain.ProductMediaType;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.product.domain.Sku;
import com.inkstone.product.mapper.ProductMapper;
import com.inkstone.product.mapper.ProductMediaMapper;
import com.inkstone.product.mapper.SkuMapper;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** 商家端商品的数据读取：按店铺取商品（他店与已删除一律 12404）、批量取媒体与 SKU、把库中当前值组装为 {@link ProductContent}。 */
@Component
class ProductStore {

    private final ProductMapper productMapper;
    private final ProductMediaMapper mediaMapper;
    private final SkuMapper skuMapper;
    private final DescriptionCodec descriptionCodec;

    ProductStore(
            ProductMapper productMapper,
            ProductMediaMapper mediaMapper,
            SkuMapper skuMapper,
            DescriptionCodec descriptionCodec) {
        this.productMapper = productMapper;
        this.mediaMapper = mediaMapper;
        this.skuMapper = skuMapper;
        this.descriptionCodec = descriptionCodec;
    }

    /** 本店未删除的商品，不加锁（归属校验，coding-standards 6-4）；查不到 → 12404。 */
    Product findOwned(long shopId, long productId) {
        return require(productMapper.selectOne(owned(shopId, productId)));
    }

    /** 事务内锁商品行并复核归属（api/product.md 1 节「并发」，全局加锁顺序中商品处于末位）；查不到 → 12404。 */
    Product lockOwned(long shopId, long productId) {
        return require(productMapper.selectOne(owned(shopId, productId).last("FOR UPDATE")));
    }

    /** 各商品的图片与视频，同一商品内按类型、顺序排列。 */
    Map<Long, List<ProductMedia>> mediaOf(Collection<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        return mediaMapper
                .selectList(new LambdaQueryWrapper<ProductMedia>()
                        .in(ProductMedia::getProductId, productIds)
                        .orderByAsc(ProductMedia::getProductId, ProductMedia::getSortNo))
                .stream()
                .collect(Collectors.groupingBy(ProductMedia::getProductId));
    }

    /** 各商品的 SKU，按 ID 升序。 */
    Map<Long, List<Sku>> skusOf(Collection<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        return skuMapper
                .selectList(new LambdaQueryWrapper<Sku>()
                        .in(Sku::getProductId, productIds)
                        .orderByAsc(Sku::getId))
                .stream()
                .collect(Collectors.groupingBy(Sku::getProductId));
    }

    /** 库中当前值（上架必填检查、详情回填）。孤品价格取其唯一 SKU 的价格。 */
    ProductContent contentOf(Product product, List<ProductMedia> media, List<Sku> skus) {
        List<Long> images = media.stream()
                .filter(item -> item.getMediaType() == ProductMediaType.IMAGE)
                .sorted(Comparator.comparing(ProductMedia::getSortNo))
                .map(ProductMedia::getFileId)
                .toList();
        Long video = media.stream()
                .filter(item -> item.getMediaType() == ProductMediaType.VIDEO)
                .map(ProductMedia::getFileId)
                .findFirst()
                .orElse(null);
        ProductAttributes attributes = new ProductAttributes(
                product.getStoneType(),
                product.getStoneOtherName(),
                product.getMaterialName(),
                product.getLengthMm(),
                product.getWidthMm(),
                product.getHeightMm(),
                product.getWeightG(),
                product.getShape(),
                product.getIsBoxIncluded(),
                product.getDrainageType(),
                product.getIsDrainPipeIncluded());
        return new ProductContent(
                product.getCategory(),
                product.getName(),
                images,
                video,
                attributes,
                descriptionCodec.fromJson(product.getDescription()),
                Boolean.TRUE.equals(product.getIsPhotoPledged()),
                skus.size() == 1 && isUnique(product) ? skus.getFirst().getPrice() : null);
    }

    static boolean isUnique(Product product) {
        return product.getProductType() == ProductType.UNIQUE;
    }

    private static LambdaQueryWrapper<Product> owned(long shopId, long productId) {
        return new LambdaQueryWrapper<Product>()
                .eq(Product::getId, productId)
                .eq(Product::getShopId, shopId)
                .ne(Product::getStatus, ProductStatus.DELETED);
    }

    private static Product require(Product product) {
        if (product == null) {
            throw BizException.of(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }
}
