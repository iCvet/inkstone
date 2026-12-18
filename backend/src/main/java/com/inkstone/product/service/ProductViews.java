package com.inkstone.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.time.BeijingTime;
import com.inkstone.product.domain.DescriptionBlock;
import com.inkstone.product.domain.EditableScope;
import com.inkstone.product.domain.MerchantProductAction;
import com.inkstone.product.domain.MerchantProductRules;
import com.inkstone.product.domain.Product;
import com.inkstone.product.domain.ProductContent;
import com.inkstone.product.domain.ProductMedia;
import com.inkstone.product.domain.ProductMediaType;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.product.domain.Sku;
import com.inkstone.product.domain.Spec;
import com.inkstone.product.domain.SpecValue;
import com.inkstone.product.dto.merchant.DescriptionBlockView;
import com.inkstone.product.dto.merchant.MerchantProductDetail;
import com.inkstone.product.dto.merchant.MerchantProductRow;
import com.inkstone.product.dto.merchant.ProductActions;
import com.inkstone.product.dto.merchant.ProductAttributesView;
import com.inkstone.product.dto.merchant.SevenDayReturn;
import com.inkstone.product.dto.merchant.SkuView;
import com.inkstone.product.dto.merchant.SpecView;
import com.inkstone.product.mapper.SpecMapper;
import com.inkstone.product.mapper.SpecValueMapper;
import com.inkstone.product.port.SkuOrderReferencePort;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.service.FileRefService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** 商家端商品的响应组装：详情（API-071～073）、列表行（API-070）、描述块与可用操作。 */
@Component
class ProductViews {

    static final String SHOP_FROZEN_REASON = "店铺已冻结";
    static final String STOCK_FIXED_NOTE = "孤品库存固定为 1";
    static final String RELIST_HINT = "请确认实物在手后再重新上架";
    static final String LOCKED_NOTICE = "商品已被拍下，无法修改：价格、图片、类目属性等不可编辑，「下架」不可用；只能修改商品描述。买家付款超时或取消后恢复「在售」。";
    static final String ON_SALE_NOTICE = "改价保存后立即生效；已提交的订单仍按下单时的价格";
    static final String SOLD_NOTICE = "已售出：只能修改商品描述；订单中保存的是下单时的商品快照，修改不影响已有订单。";
    static final String OFF_SHELF_NOTICE = "已下架：可以修改全部字段并重新上架。";
    static final String VIOLATION_OFF_NOTICE = "可以修改内容并保存；违规下架的商品需平台解除后才能上架";

    /** {@code disabled_reasons} 中按状态表给出原因的操作（{@code edit} 只在店铺冻结时出现）。 */
    private static final Map<String, MerchantProductAction> REASON_KEYS = reasonKeys();

    private final ProductStore store;
    private final SpecMapper specMapper;
    private final SpecValueMapper specValueMapper;
    private final FileRefService fileRefService;
    private final ObjectProvider<SkuOrderReferencePort> skuOrderReferences;

    ProductViews(
            ProductStore store,
            SpecMapper specMapper,
            SpecValueMapper specValueMapper,
            FileRefService fileRefService,
            ObjectProvider<SkuOrderReferencePort> skuOrderReferences) {
        this.store = store;
        this.specMapper = specMapper;
        this.specValueMapper = specValueMapper;
        this.fileRefService = fileRefService;
        this.skuOrderReferences = skuOrderReferences;
    }

    MerchantProductDetail detail(Product product, boolean shopFrozen, CurrentUser viewer) {
        long productId = product.getId();
        List<ProductMedia> media = store.mediaOf(List.of(productId)).getOrDefault(productId, List.of());
        List<Sku> skus = store.skusOf(List.of(productId)).getOrDefault(productId, List.of());
        ProductContent content = store.contentOf(product, media, skus);
        List<Long> fileIds = Stream.of(
                        content.imageFileIds().stream(),
                        Stream.ofNullable(content.videoFileId()),
                        content.descriptionImageFileIds().stream())
                .flatMap(Function.identity())
                .toList();
        Map<Long, FileRef> files = fileRefService.findAll(fileIds, viewer);
        Set<Long> referenced = referencedSkuIds(skus.stream().map(Sku::getId).toList());
        boolean unique = product.getProductType() == ProductType.UNIQUE;
        List<SpecView> specs = new ArrayList<>();
        List<SkuView> skuViews = new ArrayList<>();
        if (unique) {
            skus.forEach(sku -> skuViews.add(new SkuView(
                    sku.getId(),
                    List.of(),
                    List.of(),
                    sku.getPrice(),
                    sku.getStock(),
                    referenced.contains(sku.getId()))));
        } else {
            addStandardSpecs(productId, skus, referenced, specs, skuViews);
        }
        ProductStatus status = product.getStatus();
        boolean everOrdered = Boolean.TRUE.equals(product.getIsEverOrdered());
        return new MerchantProductDetail(
                productId,
                product.getProductType(),
                content.category(),
                content.name(),
                content.imageFileIds(),
                // 与 image_file_ids 按下标对应：找不到的文件位置为 null，不缩短数组（API-071「同序」）
                content.imageFileIds().stream().map(files::get).toList(),
                content.videoFileId(),
                content.videoFileId() == null ? null : files.get(content.videoFileId()),
                ProductAttributesView.of(content.attributes()),
                descriptionViews(content.description(), files),
                content.isPhotoPledged(),
                content.price(),
                specs,
                skuViews,
                status,
                status.label(),
                SevenDayReturn.of(product.getProductType()),
                unique ? STOCK_FIXED_NOTE : null,
                EditableScope.of(status),
                topNotice(product),
                product.getViolationReason(),
                offset(product.getViolationAt()),
                everOrdered,
                actions(status, everOrdered, shopFrozen),
                offset(product.getListedAt()),
                offset(product.getUpdatedAt()));
    }

    List<MerchantProductRow> rows(List<Product> products, boolean shopFrozen, CurrentUser viewer) {
        List<Long> productIds = products.stream().map(Product::getId).toList();
        Map<Long, List<ProductMedia>> media = store.mediaOf(productIds);
        Map<Long, List<Sku>> skus = store.skusOf(productIds);
        Map<Long, Long> mainImages = new LinkedHashMap<>();
        media.forEach((productId, items) -> items.stream()
                .filter(item -> item.getMediaType() == ProductMediaType.IMAGE)
                .min(Comparator.comparing(ProductMedia::getSortNo))
                .ifPresent(item -> mainImages.put(productId, item.getFileId())));
        Map<Long, FileRef> files = fileRefService.findAll(mainImages.values(), viewer);
        List<MerchantProductRow> rows = new ArrayList<>();
        for (Product product : products) {
            Long mainImageId = mainImages.get(product.getId());
            FileRef mainImage = mainImageId == null ? null : files.get(mainImageId);
            rows.add(row(product, skus.getOrDefault(product.getId(), List.of()), mainImage, shopFrozen));
        }
        return rows;
    }

    /** 描述块的响应形式（API-074）：图片块附文件对象。 */
    List<DescriptionBlockView> descriptionViews(List<DescriptionBlock> description, CurrentUser viewer) {
        return descriptionViews(
                description, fileRefService.findAll(ProductContent.descriptionImageFileIds(description), viewer));
    }

    /** 描述块的响应形式：图片块附文件对象。 */
    List<DescriptionBlockView> descriptionViews(List<DescriptionBlock> description, Map<Long, FileRef> files) {
        return description.stream()
                .map(block -> block.isImage()
                        ? DescriptionBlockView.image(block.fileId(), files.get(block.fileId()))
                        : DescriptionBlockView.text(block.text()))
                .toList();
    }

    /**
     * 可用操作（4.2 {@code actions}），规则见 {@link MerchantProductRules}：只为该状态下存在、但被禁止的操作给原因（「—」的操作不给键）。
     * 店铺冻结时全部写操作为 {@code false}：存在的操作有业务原因的用业务原因，其余为「店铺已冻结」，并增加 {@code edit} 键。
     */
    static ProductActions actions(ProductStatus status, boolean everOrdered, boolean shopFrozen) {
        boolean descriptionOnly = MerchantProductRules.isDescriptionOnly(status);
        Map<String, String> reasons = new LinkedHashMap<>();
        if (shopFrozen) {
            reasons.put("edit", SHOP_FROZEN_REASON);
        }
        for (Map.Entry<String, MerchantProductAction> key : REASON_KEYS.entrySet()) {
            MerchantProductAction action = key.getValue();
            MerchantProductRules.disabledReason(status, everOrdered, action)
                    .or(() -> shopFrozen && MerchantProductRules.exists(status, everOrdered, action)
                            ? Optional.of(SHOP_FROZEN_REASON)
                            : Optional.empty())
                    .ifPresent(reason -> reasons.put(key.getKey(), reason));
        }
        if (shopFrozen) {
            return new ProductActions(false, descriptionOnly, false, false, false, reasons);
        }
        return new ProductActions(
                allowed(status, everOrdered, MerchantProductAction.EDIT_DESCRIPTION),
                descriptionOnly,
                allowed(status, everOrdered, MerchantProductAction.LIST),
                allowed(status, everOrdered, MerchantProductAction.DELIST),
                allowed(status, everOrdered, MerchantProductAction.DELETE),
                reasons);
    }

    private static Map<String, MerchantProductAction> reasonKeys() {
        Map<String, MerchantProductAction> keys = new LinkedHashMap<>();
        keys.put("list", MerchantProductAction.LIST);
        keys.put("delete", MerchantProductAction.DELETE);
        keys.put("delist", MerchantProductAction.DELIST);
        return Collections.unmodifiableMap(keys);
    }

    static OffsetDateTime offset(LocalDateTime time) {
        return time == null ? null : time.atZone(BeijingTime.ZONE).toOffsetDateTime();
    }

    private MerchantProductRow row(Product product, List<Sku> skus, FileRef mainImage, boolean shopFrozen) {
        boolean unique = product.getProductType() == ProductType.UNIQUE;
        boolean everOrdered = Boolean.TRUE.equals(product.getIsEverOrdered());
        BigDecimal price =
                skus.stream().map(Sku::getPrice).min(Comparator.naturalOrder()).orElse(null);
        MerchantProductRow.StockSummary stock = unique
                ? new MerchantProductRow.StockSummary(1, 1, true)
                : new MerchantProductRow.StockSummary(
                        skus.stream().mapToInt(Sku::getStock).sum(), skus.size(), false);
        boolean soldOut = !unique && !skus.isEmpty() && skus.stream().allMatch(sku -> sku.getStock() == 0);
        return new MerchantProductRow(
                product.getId(),
                product.getName(),
                product.getProductType(),
                product.getCategory(),
                mainImage == null
                        ? null
                        : new MerchantProductRow.MainImage(mainImage.fileId(), mainImage.thumbSmallUrl()),
                price,
                !unique,
                stock,
                product.getStatus(),
                product.getStatus().label(),
                soldOut,
                product.getViolationReason(),
                offset(product.getViolationAt()),
                everOrdered,
                unique && everOrdered && product.getStatus() == ProductStatus.OFF_SHELF ? RELIST_HINT : null,
                actions(product.getStatus(), everOrdered, shopFrozen),
                offset(product.getUpdatedAt()));
    }

    /** 按状态的顶部提示（API-071 {@code top_notice}，PG-111）；违规下架的原因行由前端按 {@code violation_reason} / {@code violation_at} 组装。 */
    static String topNotice(Product product) {
        return switch (product.getStatus()) {
            case ON_SALE -> ON_SALE_NOTICE;
            case LOCKED -> LOCKED_NOTICE;
            case SOLD -> SOLD_NOTICE;
            case OFF_SHELF ->
                ProductStore.isUnique(product) && Boolean.TRUE.equals(product.getIsEverOrdered())
                        ? OFF_SHELF_NOTICE + RELIST_HINT + "。"
                        : OFF_SHELF_NOTICE;
            case VIOLATION_OFF -> VIOLATION_OFF_NOTICE;
            case DRAFT, DELETED -> null;
        };
    }

    private static boolean allowed(ProductStatus status, boolean everOrdered, MerchantProductAction action) {
        return MerchantProductRules.denial(status, everOrdered, action).isEmpty();
    }

    /** 被未完成订单引用的 SKU；trade 尚未实现端口时为空集。 */
    private Set<Long> referencedSkuIds(Collection<Long> skuIds) {
        SkuOrderReferencePort port = skuOrderReferences.getIfAvailable();
        if (port == null || skuIds.isEmpty()) {
            return Set.of();
        }
        return port.findReferencedSkuIds(skuIds);
    }

    /** 标准品的规格维度、规格值与 SKU（只读回填；标准品的编辑由 S2 实现）。 */
    private void addStandardSpecs(
            long productId, List<Sku> skus, Set<Long> referencedSkus, List<SpecView> specs, List<SkuView> skuViews) {
        List<Spec> dimensions = specMapper.selectList(
                new LambdaQueryWrapper<Spec>().eq(Spec::getProductId, productId).orderByAsc(Spec::getSortNo));
        List<SpecValue> values = dimensions.isEmpty()
                ? List.of()
                : specValueMapper.selectList(new LambdaQueryWrapper<SpecValue>()
                        .in(
                                SpecValue::getSpecId,
                                dimensions.stream().map(Spec::getId).toList())
                        .orderByAsc(SpecValue::getSpecId, SpecValue::getSortNo));
        Map<Long, String> valueNames =
                values.stream().collect(Collectors.toMap(SpecValue::getId, SpecValue::getValueName));
        Set<Long> referencedValues = new LinkedHashSet<>();
        for (Sku sku : skus) {
            List<Long> valueIds = Stream.of(sku.getSpecValue1Id(), sku.getSpecValue2Id())
                    .filter(Objects::nonNull)
                    .toList();
            boolean referenced = referencedSkus.contains(sku.getId());
            if (referenced) {
                referencedValues.addAll(valueIds);
            }
            skuViews.add(new SkuView(
                    sku.getId(),
                    valueIds.stream().map(valueNames::get).toList(),
                    valueIds,
                    sku.getPrice(),
                    sku.getStock(),
                    referenced));
        }
        for (Spec dimension : dimensions) {
            specs.add(new SpecView(
                    dimension.getId(),
                    dimension.getName(),
                    values.stream()
                            .filter(value -> value.getSpecId().equals(dimension.getId()))
                            .map(value -> new SpecView.Value(
                                    value.getId(), value.getValueName(), referencedValues.contains(value.getId())))
                            .toList()));
        }
    }
}
