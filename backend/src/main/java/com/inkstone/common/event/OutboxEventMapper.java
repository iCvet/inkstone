package com.inkstone.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** {@code sys_outbox_event} 数据访问；只由 {@link OutboxEventStore} 使用。 */
@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEvent> {

    /**
     * 待投递积压（{@code mapper/event/OutboxEventMapper.xml}）。
     *
     * @return {@code pending_count}（数量）与 {@code oldest_occurred_at}（最早发生时刻；没有积压时为 {@code null}，键可能缺省）
     */
    Map<String, Object> selectBacklog();
}
