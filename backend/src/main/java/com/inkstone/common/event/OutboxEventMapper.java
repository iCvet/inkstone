package com.inkstone.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** {@code sys_outbox_event} 数据访问；只由 {@link OutboxEventStore} 使用。 */
@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEvent> {}
