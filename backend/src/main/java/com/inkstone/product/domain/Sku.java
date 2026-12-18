package com.inkstone.product.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** SKU（database.md 4.15 {@code prd_sku}）：孤品固定 1 条、无规格、库存 1；{@code spec_key} 为生成列，不在实体中。 */
@TableName("prd_sku")
public class Sku {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;
    private Long specValue1Id;
    private Long specValue2Id;
    private BigDecimal price;
    private Integer stock;
    private Long imageFileId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getSpecValue1Id() {
        return specValue1Id;
    }

    public void setSpecValue1Id(Long specValue1Id) {
        this.specValue1Id = specValue1Id;
    }

    public Long getSpecValue2Id() {
        return specValue2Id;
    }

    public void setSpecValue2Id(Long specValue2Id) {
        this.specValue2Id = specValue2Id;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Long getImageFileId() {
        return imageFileId;
    }

    public void setImageFileId(Long imageFileId) {
        this.imageFileId = imageFileId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
