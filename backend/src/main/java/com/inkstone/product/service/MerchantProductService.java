package com.inkstone.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.text.CodePoints;
import com.inkstone.product.domain.DescriptionBlock;
import com.inkstone.product.domain.ListingProblem;
import com.inkstone.product.domain.MerchantProductAction;
import com.inkstone.product.domain.MerchantProductRules;
import com.inkstone.product.domain.Product;
import com.inkstone.product.domain.ProductAttributes;
import com.inkstone.product.domain.ProductContent;
import com.inkstone.product.domain.ProductFormRules;
import com.inkstone.product.domain.ProductMedia;
import com.inkstone.product.domain.ProductMediaType;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.product.domain.Sku;
import com.inkstone.product.dto.merchant.CreateProductRequest;
import com.inkstone.product.dto.merchant.DescriptionBlockInput;
import com.inkstone.product.dto.merchant.MerchantProductDetail;
import com.inkstone.product.dto.merchant.ProductAttributesInput;
import com.inkstone.product.dto.merchant.ProductDescriptionResponse;
import com.inkstone.product.dto.merchant.ProductFormRequest;
import com.inkstone.product.dto.merchant.ProductListedResponse;
import com.inkstone.product.dto.merchant.ProductStatusResponse;
import com.inkstone.product.dto.merchant.SaveProductRequest;
import com.inkstone.product.dto.merchant.UpdateDescriptionRequest;
import com.inkstone.product.mapper.ProductMapper;
import com.inkstone.product.mapper.ProductMediaMapper;
import com.inkstone.product.mapper.SkuMapper;
import com.inkstone.product.port.ProductLifecycleListener;
import com.inkstone.shop.dto.OwnShop;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.service.FileReferenceService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商家商品写操作（api/product.md API-072～077）：新建、保存编辑、仅改描述、上架、下架、删除。校验顺序按各接口「校验顺序」：冻结 / 申请人 →
 * 字段格式 → 归属（12404）→ 事务内锁商品行 → 状态（{@link MerchantProductRules}）→ 必填（12001）→ 文件（26007）→ 写入；任何一项失败整体回滚。
 *
 * <p>标准品的发布与编辑（规格、SKU、库存乐观校验）由 S2 实现，本类对标准品的新建与保存返回 40001；仅改描述、上下架、删除与商品类型无关。
 */
@Service
public class MerchantProductService {

    static final String STANDARD_NOT_SUPPORTED = "暂不支持标准品";

    private final MerchantShopGate shopGate;
    private final ProductStore store;
    private final ProductViews views;
    private final DescriptionCodec descriptionCodec;
    private final ProductMapper productMapper;
    private final ProductMediaMapper mediaMapper;
    private final SkuMapper skuMapper;
    private final FileReferenceService fileReferences;
    private final ObjectProvider<ProductLifecycleListener> lifecycleListeners;
    private final Clock clock;

    MerchantProductService(
            MerchantShopGate shopGate,
            ProductStore store,
            ProductViews views,
            DescriptionCodec descriptionCodec,
            ProductMapper productMapper,
            ProductMediaMapper mediaMapper,
            SkuMapper skuMapper,
            FileReferenceService fileReferences,
            ObjectProvider<ProductLifecycleListener> lifecycleListeners,
            Clock clock) {
        this.shopGate = shopGate;
        this.store = store;
        this.views = views;
        this.descriptionCodec = descriptionCodec;
        this.productMapper = productMapper;
        this.mediaMapper = mediaMapper;
        this.skuMapper = skuMapper;
        this.fileReferences = fileReferences;
        this.lifecycleListeners = lifecycleListeners;
        this.clock = clock;
    }

    /**
     * API-072 新建商品，保存为草稿：只校验已填字段的格式，不校验必填。孤品有价格时建 1 条 SKU（库存 1）；未填价格的草稿暂无 SKU
     * （{@code prd_sku.price} 非空），填价格保存时再建。
     */
    @Transactional(rollbackFor = Exception.class)
    public MerchantProductDetail create(CurrentUser merchant, CreateProductRequest request) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        if (request.productType() != ProductType.UNIQUE) {
            throw BizException.invalidField("product_type", FieldErrorItem.INVALID_ENUM, STANDARD_NOT_SUPPORTED);
        }
        ProductContent content = validContent(request);
        referenceFiles(merchant, content);
        LocalDateTime now = LocalDateTime.now(clock);
        Product product = new Product();
        product.setShopId(shop.shopId());
        product.setProductType(request.productType());
        product.setStatus(ProductStatus.DRAFT);
        product.setIsEverOrdered(false);
        product.setCreatedAt(now);
        applyContent(product, content, now);
        productMapper.insert(product);
        insertMedia(product.getId(), content, now);
        if (content.price() != null) {
            insertUniqueSku(product.getId(), content.price(), now);
        }
        return views.detail(productMapper.selectById(product.getId()), false, merchant);
    }

    /**
     * API-073 保存编辑（整体更新）：在售商品校验全部上架必填，改价立即生效；已下架、违规下架商品只校验格式，但不能清空非草稿商品必须具备
     * 的字段（名称、类目、尺寸、实物承诺、孤品价格，见 {@link ProductFormRules#saveProblems}）。
     */
    @Transactional(rollbackFor = Exception.class)
    public MerchantProductDetail save(CurrentUser merchant, long productId, SaveProductRequest request) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        ProductContent content = validContent(request);
        Product product = lockForAction(shop, productId, MerchantProductAction.EDIT);
        if (product.getProductType() != ProductType.UNIQUE) {
            throw BizException.invalidField("product_type", FieldErrorItem.INVALID_ENUM, STANDARD_NOT_SUPPORTED);
        }
        List<ListingProblem> problems =
                ProductFormRules.saveProblems(product.getProductType(), product.getStatus(), content);
        if (!problems.isEmpty()) {
            throw incomplete(problems);
        }
        referenceFiles(merchant, content);
        LocalDateTime now = LocalDateTime.now(clock);
        requireUpdated(productMapper.update(null, contentUpdate(product, content, now)), product);
        mediaMapper.delete(new LambdaQueryWrapper<ProductMedia>().eq(ProductMedia::getProductId, productId));
        insertMedia(productId, content, now);
        syncUniqueSku(product, content.price(), now);
        return views.detail(productMapper.selectById(productId), false, merchant);
    }

    /** API-074 仅修改商品描述：未删除的任何状态都可以（已锁定、已售出只能用本接口）。 */
    @Transactional(rollbackFor = Exception.class)
    public ProductDescriptionResponse updateDescription(
            CurrentUser merchant, long productId, UpdateDescriptionRequest request) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        List<DescriptionBlock> description = toBlocks(request.description());
        throwIfInvalid(ProductFormRules.descriptionErrors(description));
        Product product = lockForAction(shop, productId, MerchantProductAction.EDIT_DESCRIPTION);
        fileReferences.reference(
                merchant, FilePurpose.DESCRIPTION_IMAGE, ProductContent.descriptionImageFileIds(description));
        LocalDateTime now = LocalDateTime.now(clock);
        requireUpdated(
                productMapper.update(
                        null,
                        sameStatus(product)
                                .set(Product::getDescription, descriptionCodec.toJson(description))
                                .set(Product::getUpdatedAt, now)),
                product);
        return new ProductDescriptionResponse(
                productId, views.descriptionViews(description, merchant), ProductViews.offset(now));
    }

    /** API-075 上架：草稿、已下架 → 在售；逐项检查上架必填，一次返回全部问题（12001），不通过时保持原状态。 */
    @Transactional(rollbackFor = Exception.class)
    public ProductListedResponse list(CurrentUser merchant, long productId) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        Product product = lockForAction(shop, productId, MerchantProductAction.LIST);
        ProductContent content = store.contentOf(
                product,
                store.mediaOf(List.of(productId)).getOrDefault(productId, List.of()),
                store.skusOf(List.of(productId)).getOrDefault(productId, List.of()));
        List<ListingProblem> problems = ProductFormRules.listingProblems(product.getProductType(), content);
        if (!problems.isEmpty()) {
            throw incomplete(problems);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        changeStatus(product, ProductStatus.ON_SALE, sameStatus(product).set(Product::getListedAt, now), now);
        return new ProductListedResponse(productId, ProductStatus.ON_SALE, ProductViews.offset(now));
    }

    /** API-076 下架：在售 → 已下架；买家已先拍下（已锁定）返回 12003。 */
    @Transactional(rollbackFor = Exception.class)
    public ProductStatusResponse delist(CurrentUser merchant, long productId) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        Product product = lockForAction(shop, productId, MerchantProductAction.DELIST);
        LocalDateTime now = LocalDateTime.now(clock);
        changeStatus(product, ProductStatus.OFF_SHELF, sameStatus(product), now);
        return new ProductStatusResponse(productId, ProductStatus.OFF_SHELF);
    }

    /** API-077 删除：草稿、从未产生过订单的已下架 → 已删除（终态，记录保留）；再次删除返回 12404。 */
    @Transactional(rollbackFor = Exception.class)
    public ProductStatusResponse delete(CurrentUser merchant, long productId) {
        OwnShop shop = shopGate.requireWritableShop(merchant);
        Product product = lockForAction(shop, productId, MerchantProductAction.DELETE);
        LocalDateTime now = LocalDateTime.now(clock);
        changeStatus(product, ProductStatus.DELETED, sameStatus(product).eq(Product::getIsEverOrdered, false), now);
        return new ProductStatusResponse(productId, ProductStatus.DELETED);
    }

    /** 归属（不加锁）→ 事务内锁商品行复核 → 按状态表判定该操作。 */
    private Product lockForAction(OwnShop shop, long productId, MerchantProductAction action) {
        store.findOwned(shop.shopId(), productId);
        Product product = store.lockOwned(shop.shopId(), productId);
        MerchantProductRules.denial(product.getStatus(), Boolean.TRUE.equals(product.getIsEverOrdered()), action)
                .ifPresent(code -> {
                    throw code == ErrorCode.PRODUCT_STATUS_CHANGED
                            ? statusChanged(product.getStatus())
                            : BizException.of(code);
                });
        return product;
    }

    /** 状态变更：按状态转换表复核后条件更新，再在同一事务内通知 {@link ProductLifecycleListener}。 */
    private void changeStatus(
            Product product, ProductStatus to, LambdaUpdateWrapper<Product> update, LocalDateTime now) {
        ProductStatus from = product.getStatus();
        if (!ProductStatus.canTransit(from, to)) {
            throw new IllegalStateException("product status cannot transit: " + from + " -> " + to);
        }
        requireUpdated(
                productMapper.update(null, update.set(Product::getStatus, to).set(Product::getUpdatedAt, now)),
                product);
        lifecycleListeners.orderedStream().forEach(listener -> listener.onStatusChanged(product.getId(), from, to));
    }

    /** 条件：商品仍处于加锁时读到的状态（锁内不会变化，影响 0 行说明并发控制失效，按状态已变化处理）。 */
    private static LambdaUpdateWrapper<Product> sameStatus(Product product) {
        return new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, product.getId())
                .eq(Product::getStatus, product.getStatus());
    }

    private void requireUpdated(int rows, Product product) {
        if (rows != 1) {
            throw statusChanged(productMapper.selectById(product.getId()).getStatus());
        }
    }

    private static BizException statusChanged(ProductStatus current) {
        return BizException.of(ErrorCode.PRODUCT_STATUS_CHANGED).with("current_status", current.code());
    }

    private static BizException incomplete(List<ListingProblem> problems) {
        return BizException.of(ErrorCode.PRODUCT_INCOMPLETE).with("problems", problems);
    }

    /** 请求 → 编辑内容：去首尾空白，空串视为未填；格式问题一次返回（40001）；按类目只保留适用属性。 */
    private static ProductContent validContent(ProductFormRequest request) {
        ProductAttributesInput attributes = request.attributes();
        ProductContent content = new ProductContent(
                request.category(),
                text(request.name()),
                request.imageFileIds() == null ? List.of() : request.imageFileIds(),
                request.videoFileId(),
                attributes == null
                        ? ProductAttributes.EMPTY
                        : new ProductAttributes(
                                attributes.stoneType(),
                                text(attributes.stoneOtherName()),
                                text(attributes.materialName()),
                                attributes.lengthMm(),
                                attributes.widthMm(),
                                attributes.heightMm(),
                                attributes.weightG(),
                                text(attributes.shape()),
                                attributes.isBoxIncluded(),
                                attributes.drainageType(),
                                attributes.isDrainPipeIncluded()),
                toBlocks(request.description()),
                Boolean.TRUE.equals(request.isPhotoPledged()),
                request.price());
        throwIfInvalid(ProductFormRules.formatErrors(content));
        return content.normalized();
    }

    private static List<DescriptionBlock> toBlocks(List<DescriptionBlockInput> blocks) {
        if (blocks == null) {
            return List.of();
        }
        return blocks.stream()
                .map(block -> switch (block.type()) {
                    case TEXT -> DescriptionBlock.text(CodePoints.strip(block.text()));
                    case IMAGE -> DescriptionBlock.image(block.fileId());
                })
                .toList();
    }

    private static void throwIfInvalid(List<FieldErrorItem> errors) {
        if (!errors.isEmpty()) {
            throw BizException.invalidFields(errors);
        }
    }

    /** 去首尾空白；空串视为未填。 */
    private static String text(String value) {
        String stripped = CodePoints.strip(value);
        return stripped == null || stripped.isEmpty() ? null : stripped;
    }

    /** 文件须由本人上传且用途相符（26007，按实物图、视频、描述配图的顺序报告第一个）；同时标记为已引用。 */
    private void referenceFiles(CurrentUser merchant, ProductContent content) {
        fileReferences.reference(merchant, FilePurpose.PRODUCT_IMAGE, content.imageFileIds());
        if (content.videoFileId() != null) {
            fileReferences.reference(merchant, FilePurpose.PRODUCT_VIDEO, List.of(content.videoFileId()));
        }
        fileReferences.reference(merchant, FilePurpose.DESCRIPTION_IMAGE, content.descriptionImageFileIds());
    }

    /** 新建时把编辑内容写到实体（未填的字段保持 null）。 */
    private void applyContent(Product product, ProductContent content, LocalDateTime now) {
        ProductAttributes attributes = content.attributes();
        product.setCategory(content.category());
        product.setName(content.name());
        product.setStoneType(attributes.stoneType());
        product.setStoneOtherName(attributes.stoneOtherName());
        product.setMaterialName(attributes.materialName());
        product.setLengthMm(attributes.lengthMm());
        product.setWidthMm(attributes.widthMm());
        product.setHeightMm(attributes.heightMm());
        product.setWeightG(attributes.weightG());
        product.setShape(attributes.shape());
        product.setIsBoxIncluded(attributes.isBoxIncluded());
        product.setDrainageType(attributes.drainageType());
        product.setIsDrainPipeIncluded(attributes.isDrainPipeIncluded());
        product.setDescription(descriptionCodec.toJson(content.description()));
        product.setIsPhotoPledged(content.isPhotoPledged());
        product.setUpdatedAt(now);
    }

    /** 整体更新：逐列赋值（含置空，实体更新会跳过 null 字段），条件为商品仍处于加锁时的状态。 */
    private LambdaUpdateWrapper<Product> contentUpdate(Product product, ProductContent content, LocalDateTime now) {
        ProductAttributes attributes = content.attributes();
        return sameStatus(product)
                .set(Product::getCategory, content.category())
                .set(Product::getName, content.name())
                .set(Product::getStoneType, attributes.stoneType())
                .set(Product::getStoneOtherName, attributes.stoneOtherName())
                .set(Product::getMaterialName, attributes.materialName())
                .set(Product::getLengthMm, attributes.lengthMm())
                .set(Product::getWidthMm, attributes.widthMm())
                .set(Product::getHeightMm, attributes.heightMm())
                .set(Product::getWeightG, attributes.weightG())
                .set(Product::getShape, attributes.shape())
                .set(Product::getIsBoxIncluded, attributes.isBoxIncluded())
                .set(Product::getDrainageType, attributes.drainageType())
                .set(Product::getIsDrainPipeIncluded, attributes.isDrainPipeIncluded())
                .set(Product::getDescription, descriptionCodec.toJson(content.description()))
                .set(Product::getIsPhotoPledged, content.isPhotoPledged())
                .set(Product::getUpdatedAt, now);
    }

    private void insertMedia(long productId, ProductContent content, LocalDateTime now) {
        List<Long> images = content.imageFileIds();
        for (int i = 0; i < images.size(); i++) {
            insertMedia(productId, ProductMediaType.IMAGE, images.get(i), i + 1, now);
        }
        if (content.videoFileId() != null) {
            insertMedia(productId, ProductMediaType.VIDEO, content.videoFileId(), 1, now);
        }
    }

    private void insertMedia(long productId, ProductMediaType type, long fileId, int sortNo, LocalDateTime now) {
        ProductMedia media = new ProductMedia();
        media.setProductId(productId);
        media.setMediaType(type);
        media.setFileId(fileId);
        media.setSortNo(sortNo);
        media.setCreatedAt(now);
        media.setUpdatedAt(now);
        mediaMapper.insert(media);
    }

    /**
     * 孤品价格写到其唯一 SKU：已有则改价（立即生效，已提交订单使用快照，REQ-008-AC4）；没有则新建（库存 1）。清空价格只可能发生在草稿
     * （其他状态由 {@link ProductFormRules#saveProblems} 拦下），草稿从未产生订单，直接删除其 SKU。
     */
    private void syncUniqueSku(Product product, BigDecimal price, LocalDateTime now) {
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>().eq(Sku::getProductId, product.getId()));
        if (price == null) {
            if (!skus.isEmpty() && product.getStatus() != ProductStatus.DRAFT) {
                throw new IllegalStateException("price of a non-draft unique product cannot be cleared");
            }
            skus.forEach(sku -> skuMapper.deleteById(sku.getId()));
            return;
        }
        if (skus.isEmpty()) {
            insertUniqueSku(product.getId(), price, now);
            return;
        }
        skuMapper.update(new LambdaUpdateWrapper<Sku>()
                .set(Sku::getPrice, price)
                .set(Sku::getUpdatedAt, now)
                .eq(Sku::getId, skus.getFirst().getId()));
    }

    private void insertUniqueSku(long productId, BigDecimal price, LocalDateTime now) {
        Sku sku = new Sku();
        sku.setProductId(productId);
        sku.setPrice(price);
        sku.setStock(1);
        sku.setCreatedAt(now);
        sku.setUpdatedAt(now);
        skuMapper.insert(sku);
    }
}
