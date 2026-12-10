package com.inkstone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperationTargetType;
import com.inkstone.common.audit.Operator;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.time.BeijingTime;
import com.inkstone.system.domain.OperationLog;
import com.inkstone.system.domain.OperationRecordAudience;
import com.inkstone.system.dto.OperationLogItem;
import com.inkstone.system.dto.OperationRecord;
import com.inkstone.system.mapper.OperationLogMapper;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Service;

/**
 * 对象详情「操作记录」的查询与组装（api/system.md 4.3、ux-spec 6.17）：按对象读取 {@code sys_operation_log}，时间倒序（同一秒按写入顺序
 * 倒序），走索引 {@code idx_sys_operation_log_target_type_target_id_created_at}。
 *
 * <p>{@code operator_name} 为名称本身（买家昵称 / 店铺名或申请的店铺名 / 运营账号，由前端按 6.17 渲染）：从写入时的展示名快照还原；
 * {@code SYSTEM} 为 null；买家视图中运营为 null。{@code note} 缺省取原因，需要「修改前 → 修改后」等说明的调用方传入说明函数自行组装（已按
 * 视图脱敏）。
 */
@Service
public class OperationRecordService {

    private final OperationLogMapper mapper;

    public OperationRecordService(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    /** 说明取原因。 */
    public List<OperationRecord> listRecords(
            OperationTargetType targetType, long targetId, OperationRecordAudience audience) {
        return listRecords(targetType, targetId, audience, OperationLogItem::reason);
    }

    /**
     * @param note 由日志行生成「说明」（原因、修改前后的值、批次号等，须已按 {@code audience} 脱敏）；返回 null 表示无说明
     */
    public List<OperationRecord> listRecords(
            OperationTargetType targetType,
            long targetId,
            OperationRecordAudience audience,
            Function<OperationLogItem, String> note) {
        return mapper
                .selectList(new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getTargetType, targetType.name())
                        .eq(OperationLog::getTargetId, targetId)
                        .orderByDesc(OperationLog::getCreatedAt, OperationLog::getId))
                .stream()
                .map(log -> toRecord(log, audience, note))
                .toList();
    }

    static OperationRecord toRecord(
            OperationLog log, OperationRecordAudience audience, Function<OperationLogItem, String> note) {
        OperatorType operatorType = OperatorType.valueOf(log.getOperatorType());
        OperationAction action = OperationAction.valueOf(log.getAction());
        String operatorName = audience == OperationRecordAudience.BUYER && operatorType == OperatorType.OPS
                ? null
                : Operator.nameOf(operatorType, action, log.getOperatorName());
        return new OperationRecord(
                log.getCreatedAt().atZone(BeijingTime.ZONE).toOffsetDateTime(),
                operatorType,
                operatorName,
                action,
                note.apply(new OperationLogItem(
                        operatorType, action, log.getReason(), log.getBeforeValue(), log.getAfterValue())));
    }
}
