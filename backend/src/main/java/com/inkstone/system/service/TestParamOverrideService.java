package com.inkstone.system.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.system.domain.Param;
import com.inkstone.system.domain.ParamCode;
import com.inkstone.system.domain.TechParamCode;
import com.inkstone.system.dto.OverrideParamResponse;
import com.inkstone.system.mapper.ParamMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 测试辅助：运行时覆盖参数（API-398，仅 test profile）。只接受正整数（时长类为整数分钟）；不写操作日志、不受 25001 范围限制。
 *
 * <ul>
 *   <li>P-01～P-06、P-08、P-09：更新 {@code sys_param} 并删参数缓存。表上有 {@code ck_sys_param_range} 约束，超出可调范围的值同时把
 *       {@code min_value} / {@code max_value} 放宽到包含该值（仅测试库，API-397 重置时随种子恢复）；
 *   <li>P-10～P-18：写入 {@link TechParamService} 的进程内覆盖值。
 * </ul>
 *
 * P-07 随 P-03（database.md 5.16），没有可覆盖的值，按不在白名单处理（40001）。
 */
@Service
@Profile("test")
public class TestParamOverrideService {

    /** 正整数，至多 9 位（{@code DECIMAL(12,2)} 可容纳，也不超过 {@code int}）。 */
    private static final Pattern POSITIVE_INTEGER = Pattern.compile("[1-9][0-9]{0,8}");

    private final ParamMapper paramMapper;
    private final ParamService paramService;
    private final TechParamService techParamService;
    private final Clock clock;

    public TestParamOverrideService(
            ParamMapper paramMapper, ParamService paramService, TechParamService techParamService, Clock clock) {
        this.paramMapper = paramMapper;
        this.paramService = paramService;
        this.techParamService = techParamService;
        this.clock = clock;
    }

    /**
     * @throws BizException 40001：{@code code} 不是可覆盖的参数（{@code INVALID_ENUM}）或 {@code param_value} 不是正整数
     *     （{@code INVALID}）
     */
    @Transactional(rollbackFor = Exception.class)
    public OverrideParamResponse override(String code, String paramValue) {
        Optional<ParamCode> stored = DictEnums.find(ParamCode.class, code);
        Optional<TechParamCode> tech = TechParamCode.find(code);
        if (stored.isEmpty() && tech.isEmpty()) {
            throw BizException.invalidField("code", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        if (paramValue == null || paramValue.isBlank()) {
            throw BizException.invalidField("param_value", FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
        if (!POSITIVE_INTEGER.matcher(paramValue).matches()) {
            throw BizException.invalidField("param_value", FieldErrorItem.INVALID, FieldErrorItem.MESSAGE_INVALID);
        }
        int value = Integer.parseInt(paramValue);
        if (stored.isPresent()) {
            updateStored(stored.get(), value);
        } else {
            techParamService.override(tech.get(), value);
        }
        return new OverrideParamResponse(code, paramValue);
    }

    private void updateStored(ParamCode code, int value) {
        BigDecimal decimal = BigDecimal.valueOf(value);
        int updated = paramMapper.update(
                null,
                new LambdaUpdateWrapper<Param>()
                        .set(Param::getParamValue, decimal)
                        .setSql("min_value = LEAST(min_value, {0})", decimal)
                        .setSql("max_value = GREATEST(max_value, {0})", decimal)
                        .set(Param::getUpdatedAt, LocalDateTime.now(clock))
                        .eq(Param::getCode, code.code()));
        if (updated != 1) {
            throw new IllegalStateException("sys_param row missing for " + code.code());
        }
        paramService.evictCache();
    }
}
