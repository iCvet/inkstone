package com.inkstone.product.controller;

import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.RequiresShop;
import com.inkstone.common.security.ShopAccess;
import com.inkstone.product.dto.merchant.CreateProductRequest;
import com.inkstone.product.dto.merchant.MerchantProductDetail;
import com.inkstone.product.dto.merchant.MerchantProductPage;
import com.inkstone.product.dto.merchant.ProductDescriptionResponse;
import com.inkstone.product.dto.merchant.ProductListedResponse;
import com.inkstone.product.dto.merchant.ProductStatusResponse;
import com.inkstone.product.dto.merchant.SaveProductRequest;
import com.inkstone.product.dto.merchant.UpdateDescriptionRequest;
import com.inkstone.product.service.MerchantProductQueryService;
import com.inkstone.product.service.MerchantProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家商品管理 API-070～077（api/product.md G03）：全部按当前商家的店铺过滤，写接口冻结受限。店铺身份与冻结由店铺拦截器在请求体解析之前
 * 判定（{@link RequiresShop}，api/product.md 1 节）：类上为写接口口径，读接口在方法上覆盖。
 */
@RestController
@RequiresShop(writable = true)
@RequestMapping("/api/v1/merchant/products")
public class MerchantProductController {

    private final MerchantProductService productService;
    private final MerchantProductQueryService queryService;

    public MerchantProductController(MerchantProductService productService, MerchantProductQueryService queryService) {
        this.productService = productService;
        this.queryService = queryService;
    }

    /** API-070 商品列表与状态计数。 */
    @RequiresShop
    @GetMapping
    public MerchantProductPage list(
            CurrentUser user,
            ShopAccess shop,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        return queryService.page(user, shop, status, page, pageSize);
    }

    /** API-071 商品详情（编辑回填）。 */
    @RequiresShop
    @GetMapping("/{product_id}")
    public MerchantProductDetail detail(CurrentUser user, ShopAccess shop, @PathVariable("product_id") long productId) {
        return queryService.detail(user, shop, productId);
    }

    /** API-072 新建商品（保存为草稿）。 */
    @PostMapping
    public MerchantProductDetail create(
            CurrentUser user, ShopAccess shop, @Valid @RequestBody CreateProductRequest request) {
        return productService.create(user, shop, request);
    }

    /** API-073 保存编辑（整体更新）。 */
    @PutMapping("/{product_id}")
    public MerchantProductDetail save(
            CurrentUser user,
            ShopAccess shop,
            @PathVariable("product_id") long productId,
            @Valid @RequestBody SaveProductRequest request) {
        return productService.save(user, shop, productId, request);
    }

    /** API-074 仅修改商品描述。 */
    @PutMapping("/{product_id}/description")
    public ProductDescriptionResponse updateDescription(
            CurrentUser user,
            ShopAccess shop,
            @PathVariable("product_id") long productId,
            @Valid @RequestBody UpdateDescriptionRequest request) {
        return productService.updateDescription(user, shop, productId, request);
    }

    /** API-075 上架。 */
    @PostMapping("/{product_id}/list")
    public ProductListedResponse listProduct(
            CurrentUser user, ShopAccess shop, @PathVariable("product_id") long productId) {
        return productService.list(user, shop, productId);
    }

    /** API-076 下架。 */
    @PostMapping("/{product_id}/delist")
    public ProductStatusResponse delist(CurrentUser user, ShopAccess shop, @PathVariable("product_id") long productId) {
        return productService.delist(user, shop, productId);
    }

    /** API-077 删除商品。 */
    @DeleteMapping("/{product_id}")
    public ProductStatusResponse delete(CurrentUser user, ShopAccess shop, @PathVariable("product_id") long productId) {
        return productService.delete(user, shop, productId);
    }
}
