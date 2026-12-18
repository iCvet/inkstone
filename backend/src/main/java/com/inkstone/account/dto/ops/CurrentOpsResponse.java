package com.inkstone.account.dto.ops;

import com.inkstone.account.domain.Ops;
import com.inkstone.common.audit.Operator;

/**
 * API-022 / 024 响应：当前运营身份。
 *
 * @param displayName 操作记录中的写法「运营管理员（admin）」
 */
public record CurrentOpsResponse(long opsId, String username, String displayName) {

    public static CurrentOpsResponse of(Ops ops) {
        return new CurrentOpsResponse(
                ops.getId(),
                ops.getUsername(),
                Operator.ops(ops.getId(), ops.getUsername()).displayName());
    }
}
