package com.inkstone.system.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.system.domain.Param;
import com.inkstone.system.domain.ParamCode;
import com.inkstone.system.domain.TechParamCode;
import com.inkstone.system.domain.TechParamOverride;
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
 * 测试辅助：运行时覆盖参数（API-398，仅 test profile；api/system.md V1.7）。只接受正整数，按参数（子项）的单位解释；不写操作日志、不受
 * 25001 范围限制。
 *
 * <ul>
 *   <li>P-01～P-06、P-08、P-09：更新 {@code sys_param}，提交之后删参数缓存。表上有 {@code ck_sys_param_range} 约束，超出可调范围的值在
 *       同一条 {@code UPDATE} 中把 {@code min_value} / {@code max_value} 放宽到包含该值（仅测试库，API-397 重置时随种子恢复）；
 *   <li>P-10、P-11、P-13～P-17：写入 {@link TechParamService} 的进程内覆盖值，可覆盖项与单位见 {@link TechParamOverride}。
 * </ul>
 *
 * P-07（随 P-03）、P-12 与 P-18（只经 API-400）不可覆盖：40001（{@code field=code}）。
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
     * @throws BizException 40001：{@code code} 不可覆盖（{@code INVALID_ENUM}）；{@code item} 缺失（P-10，{@code REQUIRED}）、
     *     不在该参数的子项中或对不分子项的参数传了值（{@code INVALID_ENUM}）；{@code param_value} 缺失或不是正整数
     */
    @Transactional(rollbackFor = Exception.class)
    public OverrideParamResponse override(String code, String paramValue, String item) {
        Optional<ParamCode> stored = DictEnums.find(ParamCode.class, code);
        Optional<TechParamCode> tech = TechParamCode.find(code).filter(TechParamOverride::overridable);
        if (stored.isEmpty() && tech.isEmpty()) {
            throw BizException.invalidField("code", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        Optional<TechParamOverride> target = tech.map(techCode -> resolveItem(techCode, item));
        if (stored.isPresent() && item != null && !item.isEmpty()) {
            throw BizException.invalidField("item", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        int value = parseValue(paramValue);
        if (stored.isPresent()) {
            updateStored(stored.get(), value);
            return new OverrideParamResponse(code, null, paramValue);
        }
        techParamService.override(target.orElseThrow(), value);
        return new OverrideParamResponse(code, target.get().item(), paramValue);
    }

    private static TechParamOverride resolveItem(TechParamCode code, String item) {
        if (item == null || item.isEmpty()) {
            if (TechParamOverride.hasItems(code)) {
                return TechParamOverride.defaultItem(code)
                        .orElseThrow(() -> BizException.invalidField(
                                "item", FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED));
            }
            return TechParamOverride.find(code, null).orElseThrow();
        }
        if (!TechParamOverride.hasItems(code)) {
            throw BizException.invalidField("item", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
        }
        return TechParamOverride.find(code, item)
                .orElseThrow(() ->
                        BizException.invalidField("item", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID));
    }

    private static int parseValue(String paramValue) {
        if (paramValue == null || paramValue.isBlank()) {
            throw BizException.invalidField("param_value", FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
        if (!POSITIVE_INTEGER.matcher(paramValue).matches()) {
            throw BizException.invalidField("param_value", FieldErrorItem.INVALID, FieldErrorItem.MESSAGE_INVALID);
        }
        return Integer.parseInt(paramValue);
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
        paramService.evictCacheAfterCommit();
    }
}
