package com.inkstone.product.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import com.inkstone.common.dict.ProductCategory;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品（database.md 4.11 {@code prd_product}）：孤品与标准品共用；{@code description} 为描述块 JSON 数组，经类型处理器映射为
 * {@link DescriptionBlock} 列表（coding-standards 5-12），空描述存 NULL。
 */
@TableName(value = "prd_product", autoResultMap = true)
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;
    private ProductType productType;
    private ProductCategory category;
    private String name;
    private ProductStatus status;
    private StoneType stoneType;
    private String stoneOtherName;
    private String materialName;
    private Integer lengthMm;
    private Integer widthMm;
    private Integer heightMm;
    private Integer weightG;
    private String shape;
    private Boolean isBoxIncluded;
    private DrainageType drainageType;
    private Boolean isDrainPipeIncluded;

    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<DescriptionBlock> description;

    private Boolean isPhotoPledged;
    private LocalDateTime listedAt;
    private String violationReason;
    private LocalDateTime violationAt;
    private Boolean isEverOrdered;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getShopId() {
        return shopId;
    }

    public void setShopId(Long shopId) {
        this.shopId = shopId;
    }

    public ProductType getProductType() {
        return productType;
    }

    public void setProductType(ProductType productType) {
        this.productType = productType;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public StoneType getStoneType() {
        return stoneType;
    }

    public void setStoneType(StoneType stoneType) {
        this.stoneType = stoneType;
    }

    public String getStoneOtherName() {
        return stoneOtherName;
    }

    public void setStoneOtherName(String stoneOtherName) {
        this.stoneOtherName = stoneOtherName;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public Integer getLengthMm() {
        return lengthMm;
    }

    public void setLengthMm(Integer lengthMm) {
        this.lengthMm = lengthMm;
    }

    public Integer getWidthMm() {
        return widthMm;
    }

    public void setWidthMm(Integer widthMm) {
        this.widthMm = widthMm;
    }

    public Integer getHeightMm() {
        return heightMm;
    }

    public void setHeightMm(Integer heightMm) {
        this.heightMm = heightMm;
    }

    public Integer getWeightG() {
        return weightG;
    }

    public void setWeightG(Integer weightG) {
        this.weightG = weightG;
    }

    public String getShape() {
        return shape;
    }

    public void setShape(String shape) {
        this.shape = shape;
    }

    public Boolean getIsBoxIncluded() {
        return isBoxIncluded;
    }

    public void setIsBoxIncluded(Boolean isBoxIncluded) {
        this.isBoxIncluded = isBoxIncluded;
    }

    public DrainageType getDrainageType() {
        return drainageType;
    }

    public void setDrainageType(DrainageType drainageType) {
        this.drainageType = drainageType;
    }

    public Boolean getIsDrainPipeIncluded() {
        return isDrainPipeIncluded;
    }

    public void setIsDrainPipeIncluded(Boolean isDrainPipeIncluded) {
        this.isDrainPipeIncluded = isDrainPipeIncluded;
    }

    public List<DescriptionBlock> getDescription() {
        return description;
    }

    public void setDescription(List<DescriptionBlock> description) {
        this.description = description;
    }

    public Boolean getIsPhotoPledged() {
        return isPhotoPledged;
    }

    public void setIsPhotoPledged(Boolean isPhotoPledged) {
        this.isPhotoPledged = isPhotoPledged;
    }

    public LocalDateTime getListedAt() {
        return listedAt;
    }

    public void setListedAt(LocalDateTime listedAt) {
        this.listedAt = listedAt;
    }

    public String getViolationReason() {
        return violationReason;
    }

    public void setViolationReason(String violationReason) {
        this.violationReason = violationReason;
    }

    public LocalDateTime getViolationAt() {
        return violationAt;
    }

    public void setViolationAt(LocalDateTime violationAt) {
        this.violationAt = violationAt;
    }

    public Boolean getIsEverOrdered() {
        return isEverOrdered;
    }

    public void setIsEverOrdered(Boolean isEverOrdered) {
        this.isEverOrdered = isEverOrdered;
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
