package com.inkstone.system.service;

import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.redis.KeyValueCache;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.system.domain.Param;
import com.inkstone.system.domain.ParamCode;
import com.inkstone.system.mapper.ParamMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * 业务参数读取（database.md 4.47 / 5.16、architecture.md 3.9.1）：P-01～P-06、P-08、P-09 存 {@code sys_param}，经 Redis 缓存全部 8 个
 * 参数的当前值（修改即删缓存）；Redis 不可用时 {@link KeyValueCache} 的降级实现不缓存，直接查库。
 *
 * <p>参数只影响之后新开始的计时与之后支付成功的订单（REQ-038 规则 1、2）：调用方在计时开始 / 支付成功时读取当时的值，并把截止时刻或
 * 比例快照写进业务表，之后不再回读本服务。
 */
@Service
public class ParamService {

    /** 缓存有效期：修改参数时会删除缓存，过期只是兜底（所有 Redis 键必须带过期时间，architecture.md 3.9.4）。 */
    static final Duration CACHE_TTL = Duration.ofMinutes(10);

    /** 以分钟计的时长类参数。 */
    private static final Set<ParamCode> DURATION_CODES =
            EnumSet.of(ParamCode.P01, ParamCode.P02, ParamCode.P03, ParamCode.P04, ParamCode.P05, ParamCode.P06);

    private static final TypeReference<Map<String, String>> CACHE_TYPE = new TypeReference<>() {};
    private static final Logger log = LoggerFactory.getLogger(ParamService.class);

    private final ParamMapper mapper;
    private final KeyValueCache cache;
    private final JsonMapper jsonMapper;
    private final String cacheKey;

    public ParamService(ParamMapper mapper, KeyValueCache cache, RedisKeys redisKeys, JsonMapper jsonMapper) {
        this.mapper = mapper;
        this.cache = cache;
        this.jsonMapper = jsonMapper;
        this.cacheKey = redisKeys.key("system", "param", "all");
    }

    /** 参数当前值（时长类为分钟数，P-08 为百分数，P-09 为笔数）。 */
    public BigDecimal getValue(ParamCode code) {
        BigDecimal value = currentValues().get(code);
        if (value == null) {
            throw new IllegalStateException("sys_param missing row: " + code.code());
        }
        return value;
    }

    /** 时长类参数（P-01～P-06）：截止时刻 = 计时开始时刻 + 本时长，在计时开始时计算并写入业务表。 */
    public Duration getDuration(ParamCode code) {
        if (!DURATION_CODES.contains(code)) {
            throw new IllegalArgumentException(code.code() + " is not a duration parameter");
        }
        return Duration.ofMinutes(getValue(code).longValueExact());
    }

    /** P-08 佣金比例（百分数，如 {@code 5.00} 表示 5%）：支付成功时按当时的值写入订单快照（REQ-038 规则 1）。 */
    public BigDecimal getCommissionRate() {
        return getValue(ParamCode.P08);
    }

    /** P-09 同一买家同时处于「待支付」的订单上限（笔）：提交订单时按当时的值校验（REQ-038 规则 2）。 */
    public int getPendingOrderLimit() {
        return getValue(ParamCode.P09).intValueExact();
    }

    /** 参数在库中被修改后调用（事务提交之后）：删除缓存，之后的读取回源数据库。 */
    public void evictCache() {
        cache.evict(cacheKey);
    }

    /**
     * 在修改参数的事务内调用：登记为<b>事务提交之后</b>删除缓存（回滚则不删）；不在事务同步中时立即删除。提交前删除会让并发读取把旧值重新
     * 写入缓存并保留一个 TTL（CR-T-009 问题 3），修改参数的写路径（API-391 / API-398）都用本方法。
     */
    public void evictCacheAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            evictCache();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evictCache();
            }
        });
    }

    private Map<ParamCode, BigDecimal> currentValues() {
        Optional<Map<ParamCode, BigDecimal>> cached = cache.get(cacheKey).flatMap(this::parse);
        if (cached.isPresent()) {
            return cached.get();
        }
        Map<ParamCode, BigDecimal> values = new EnumMap<>(ParamCode.class);
        Map<String, String> serialized = new LinkedHashMap<>();
        for (Param param : mapper.selectList(null)) {
            Optional<ParamCode> code = DictEnums.find(ParamCode.class, param.getCode());
            if (code.isPresent()) {
                values.put(code.get(), param.getParamValue());
                serialized.put(param.getCode(), param.getParamValue().toPlainString());
            }
        }
        cache.put(cacheKey, jsonMapper.writeValueAsString(serialized), CACHE_TTL);
        return values;
    }

    /** 缓存内容无法解析或不完整时视为未命中（回源后覆盖）。 */
    private Optional<Map<ParamCode, BigDecimal>> parse(String json) {
        try {
            Map<ParamCode, BigDecimal> values = new EnumMap<>(ParamCode.class);
            for (Map.Entry<String, String> entry :
                    jsonMapper.readValue(json, CACHE_TYPE).entrySet()) {
                DictEnums.find(ParamCode.class, entry.getKey())
                        .ifPresent(code -> values.put(code, new BigDecimal(entry.getValue())));
            }
            return values.size() == ParamCode.values().length ? Optional.of(values) : Optional.empty();
        } catch (JacksonException | NumberFormatException e) {
            log.debug("param cache unreadable, reloading from database: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
