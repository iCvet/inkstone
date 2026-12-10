package com.inkstone.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 业务参数（database.md 4.47 {@code sys_param}）：P-01～P-06、P-08、P-09 共 8 行，时长类以分钟计。 */
@TableName("sys_param")
public class Param {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private BigDecimal paramValue;
    private String unit;
    private BigDecimal minValue;
    private BigDecimal maxValue;
    private Integer valueScale;
    private Boolean isOpsEditable;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getParamValue() {
        return paramValue;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getMinValue() {
        return minValue;
    }

    public BigDecimal getMaxValue() {
        return maxValue;
    }

    public Integer getValueScale() {
        return valueScale;
    }

    public Boolean getIsOpsEditable() {
        return isOpsEditable;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setParamValue(BigDecimal paramValue) {
        this.paramValue = paramValue;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setMinValue(BigDecimal minValue) {
        this.minValue = minValue;
    }

    public void setMaxValue(BigDecimal maxValue) {
        this.maxValue = maxValue;
    }

    public void setValueScale(Integer valueScale) {
        this.valueScale = valueScale;
    }

    public void setIsOpsEditable(Boolean isOpsEditable) {
        this.isOpsEditable = isOpsEditable;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
