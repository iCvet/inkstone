package com.inkstone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkstone.system.domain.OperationLog;
import org.apache.ibatis.annotations.Mapper;

/** {@code sys_operation_log} 数据访问：只插入与查询（只追加表，不写 UPDATE / DELETE）。 */
@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {}
