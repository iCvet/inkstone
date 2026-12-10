package com.inkstone.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import java.time.LocalDateTime;
import java.util.Map;

/** 操作日志（database.md 4.48 {@code sys_operation_log}，只追加、禁止物理删除）；前后值为 JSON 对象。 */
@TableName(value = "sys_operation_log", autoResultMap = true)
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String operatorType;
    private Long operatorId;
    private String operatorName;
    private String action;
    private String targetType;
    private Long targetId;
    private String reason;

    @TableField(typeHandler = Jackson3TypeHandler.class)
    private Map<String, Object> beforeValue;

    @TableField(typeHandler = Jackson3TypeHandler.class)
    private Map<String, Object> afterValue;

    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOperatorType() {
        return operatorType;
    }

    public void setOperatorType(String operatorType) {
        this.operatorType = operatorType;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Map<String, Object> getBeforeValue() {
        return beforeValue;
    }

    public void setBeforeValue(Map<String, Object> beforeValue) {
        this.beforeValue = beforeValue;
    }

    public Map<String, Object> getAfterValue() {
        return afterValue;
    }

    public void setAfterValue(Map<String, Object> afterValue) {
        this.afterValue = afterValue;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
