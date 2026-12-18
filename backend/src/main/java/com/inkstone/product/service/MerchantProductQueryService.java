package com.inkstone.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.web.PageQuery;
import com.inkstone.product.domain.Product;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.dto.merchant.MerchantProductDetail;
import com.inkstone.product.dto.merchant.MerchantProductPage;
import com.inkstone.product.mapper.ProductMapper;
import com.inkstone.shop.dto.OwnShop;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 商家商品查询（api/product.md API-070 列表与状态计数、API-071 详情）：只返回当前商家店铺的未删除商品；店铺冻结时照常可查。 */
@Service
public class MerchantProductQueryService {

    static final int DEFAULT_PAGE_SIZE = 20;
    static final String ALL = "ALL";

    private final MerchantShopGate shopGate;
    private final ProductStore store;
    private final ProductViews views;
    private final ProductMapper productMapper;

    MerchantProductQueryService(
            MerchantShopGate shopGate, ProductStore store, ProductViews views, ProductMapper productMapper) {
        this.shopGate = shopGate;
        this.store = store;
        this.views = views;
        this.productMapper = productMapper;
    }

    /**
     * API-070：按更新时间倒序分页；{@code status} 为状态页签（不传为全部，不含已删除），{@code status_counts} 为本店各状态数量。
     * 类型筛选（S2）与按商品定位（S4）不在本迭代。
     */
    @Transactional(readOnly = true, rollbackFor = Exception.class)
    public MerchantProductPage page(CurrentUser merchant, String status, Integer page, Integer pageSize) {
        OwnShop shop = shopGate.requireShop(merchant);
        ProductStatus statusFilter = statusFilter(status);
        PageQuery query = PageQuery.of(page, pageSize, DEFAULT_PAGE_SIZE);
        long total = productMapper.selectCount(filter(shop.shopId(), statusFilter));
        query = query.clampTo(total);
        List<Product> products = total == 0
                ? List.of()
                : productMapper.selectList(filter(shop.shopId(), statusFilter)
                        .orderByDesc(Product::getUpdatedAt, Product::getId)
                        .last("LIMIT " + query.pageSize() + " OFFSET " + query.offset()));
        return new MerchantProductPage(
                views.rows(products, shop.isFrozen(), merchant),
                total,
                query.page(),
                query.pageSize(),
                statusCounts(shop.shopId()),
                shop.status());
    }

    /** API-071：编辑回填。他店商品与已删除商品 → 12404。 */
    @Transactional(readOnly = true, rollbackFor = Exception.class)
    public MerchantProductDetail detail(CurrentUser merchant, long productId) {
        OwnShop shop = shopGate.requireShop(merchant);
        return views.detail(store.findOwned(shop.shopId(), productId), shop.isFrozen(), merchant);
    }

    /** 状态页签白名单：{@code DELETED} 不可查询（R1）。 */
    private static ProductStatus statusFilter(String status) {
        if (status == null) {
            return null;
        }
        return DictEnums.find(ProductStatus.class, status)
                .filter(found -> found != ProductStatus.DELETED)
                .orElseThrow(() -> BizException.invalidField(
                        "status", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID));
    }

    private static LambdaQueryWrapper<Product> filter(long shopId, ProductStatus status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>().eq(Product::getShopId, shopId);
        return status == null
                ? wrapper.ne(Product::getStatus, ProductStatus.DELETED)
                : wrapper.eq(Product::getStatus, status);
    }

    /** 各状态数量（不含已删除），未出现的状态为 0；{@code ALL} 为合计。 */
    private Map<String, Long> statusCounts(long shopId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put(ALL, 0L);
        for (ProductStatus status : ProductStatus.values()) {
            if (status != ProductStatus.DELETED) {
                counts.put(status.code(), 0L);
            }
        }
        List<Map<String, Object>> rows = productMapper.selectMaps(new QueryWrapper<Product>()
                .select("status", "COUNT(*) AS cnt")
                .eq("shop_id", shopId)
                .ne("status", ProductStatus.DELETED.code())
                .groupBy("status"));
        long all = 0;
        for (Map<String, Object> row : rows) {
            long count = ((Number) row.get("cnt")).longValue();
            counts.put((String) row.get("status"), count);
            all += count;
        }
        counts.put(ALL, all);
        return counts;
    }
}
