package com.inkstone.system.dto;

import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperatorType;
import java.util.Map;

/**
 * 供调用方组装操作记录「说明」的一条日志内容（不含操作人身份信息），见 {@code OperationRecordService}。
 *
 * @param operatorType 操作人类型
 * @param action 动作
 * @param reason 原因；没有时为 null
 * @param beforeValue 修改前的值；没有时为 null
 * @param afterValue 修改后的值；没有时为 null
 */
public record OperationLogItem(
        OperatorType operatorType,
        OperationAction action,
        String reason,
        Map<String, Object> beforeValue,
        Map<String, Object> afterValue) {}
