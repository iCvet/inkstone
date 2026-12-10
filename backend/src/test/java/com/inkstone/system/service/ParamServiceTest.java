package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.inkstone.common.redis.KeyValueCache;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.system.domain.Param;
import com.inkstone.system.domain.ParamCode;
import com.inkstone.system.mapper.ParamMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

class ParamServiceTest {

    private static final String KEY = "ink:test:system:param:all";

    private final ParamMapper mapper = mock(ParamMapper.class);
    private final KeyValueCache cache = mock(KeyValueCache.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ParamService service = new ParamService(mapper, cache, new RedisKeys("test"), jsonMapper);

    @Test
    @DisplayName("architecture.md 3.9.1 缓存未命中：查库并把 8 个参数写入缓存（带过期时间）")
    void loadsFromDatabaseAndCachesOnMiss() {
        when(cache.get(KEY)).thenReturn(Optional.empty());
        when(mapper.selectList(any())).thenReturn(seedRows());

        assertThat(service.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(30));

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(cache).put(eq(KEY), json.capture(), eq(ParamService.CACHE_TTL));
        assertThat(jsonMapper.readValue(json.getValue(), Map.class))
                .hasSize(8)
                .containsEntry("P-01", "30")
                .containsEntry("P-08", "5.00");
    }

    @Test
    @DisplayName("architecture.md 3.9.1 缓存命中：不查库")
    void readsFromCache() {
        when(cache.get(KEY)).thenReturn(Optional.of(cachedJson("15")));

        assertThat(service.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(15));
        assertThat(service.getCommissionRate()).isEqualByComparingTo("5.00");
        assertThat(service.getPendingOrderLimit()).isEqualTo(5);
        verify(mapper, never()).selectList(any());
    }

    @Test
    @DisplayName("缓存内容不可解析或缺项时按未命中处理：回源数据库并覆盖缓存")
    void reloadsWhenCacheUnreadable() {
        when(cache.get(KEY)).thenReturn(Optional.of("{not json"), Optional.of("{\"P-01\":\"30\"}"));
        when(mapper.selectList(any())).thenReturn(seedRows());

        assertThat(service.getValue(ParamCode.P09)).isEqualByComparingTo("5");
        assertThat(service.getValue(ParamCode.P09)).isEqualByComparingTo("5");

        verify(cache, org.mockito.Mockito.times(2)).put(eq(KEY), anyString(), eq(ParamService.CACHE_TTL));
    }

    @Test
    @DisplayName("REQ-038 规则 1 佣金比例按百分数读取（支付成功时写快照）")
    void commissionRateIsPercent() {
        when(cache.get(KEY)).thenReturn(Optional.empty());
        when(mapper.selectList(any())).thenReturn(seedRows());

        assertThat(service.getCommissionRate()).isEqualByComparingTo(new BigDecimal("5.00"));
    }

    @Test
    @DisplayName("非时长类参数不能按时长读取；库中缺行视为配置错误")
    void rejectsMisuse() {
        when(cache.get(KEY)).thenReturn(Optional.empty());
        when(mapper.selectList(any())).thenReturn(List.of(row("P-01", "30")));

        assertThatThrownBy(() -> service.getDuration(ParamCode.P08)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getValue(ParamCode.P02)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("api/system.md 第 1 节 修改即删缓存")
    void evictDeletesCacheKey() {
        service.evictCache();

        verify(cache).evict(KEY);
    }

    @Test
    @DisplayName("CR-T-009 问题 3 事务内修改参数：缓存在提交之后才删除（提交前的并发读不会把旧值回填后保留）；回滚不删；无事务立即删")
    void evictsAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.evictCacheAfterCommit();
            verify(cache, never()).evict(KEY);

            List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
            synchronizations.forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            verify(cache, never()).evict(KEY);

            synchronizations.forEach(TransactionSynchronization::afterCommit);
            verify(cache).evict(KEY);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        service.evictCacheAfterCommit();
        verify(cache, times(2)).evict(KEY);
    }

    private static String cachedJson(String p01) {
        return "{\"P-01\":\"" + p01 + "\",\"P-02\":\"14400\",\"P-03\":\"10080\",\"P-04\":\"2880\",\"P-05\":\"10080\","
                + "\"P-06\":\"14400\",\"P-08\":\"5.00\",\"P-09\":\"5\"}";
    }

    static List<Param> seedRows() {
        List<Param> rows = new ArrayList<>();
        rows.add(row("P-01", "30"));
        rows.add(row("P-02", "14400"));
        rows.add(row("P-03", "10080"));
        rows.add(row("P-04", "2880"));
        rows.add(row("P-05", "10080"));
        rows.add(row("P-06", "14400"));
        rows.add(row("P-08", "5.00"));
        rows.add(row("P-09", "5"));
        return rows;
    }

    static Param row(String code, String value) {
        Param param = new Param();
        param.setCode(code);
        param.setParamValue(new BigDecimal(value));
        return param;
    }
}
