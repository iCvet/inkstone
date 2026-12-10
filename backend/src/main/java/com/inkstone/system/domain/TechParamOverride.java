package com.inkstone.system.domain;

import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * API-398 可覆盖的技术参数取值（api/system.md V1.7「可覆盖项与单位」）：每项为一个参数（或复合参数的一个子项 {@code item}）及覆盖值的单位。
 * P-12、P-18 只经 API-400 调整，P-10 验证码位数不可覆盖，均不在本枚举。
 */
public enum TechParamOverride {
    P10_TTL(TechParamCode.P10, "ttl", ChronoUnit.MINUTES),
    P10_RESEND_INTERVAL(TechParamCode.P10, "resend_interval", ChronoUnit.SECONDS),
    P10_DAILY_LIMIT(TechParamCode.P10, "daily_limit", null),
    P11_LOCK_DURATION(TechParamCode.P11, "lock_duration", ChronoUnit.MINUTES),
    P11_MAX_FAILURES(TechParamCode.P11, "max_failures", null),
    P13(TechParamCode.P13, null, ChronoUnit.SECONDS),
    P14(TechParamCode.P14, null, ChronoUnit.MINUTES),
    P15(TechParamCode.P15, null, null),
    P16(TechParamCode.P16, null, ChronoUnit.MINUTES),
    P17(TechParamCode.P17, null, null);

    private final TechParamCode code;
    private final String item;
    private final ChronoUnit unit;

    TechParamOverride(TechParamCode code, String item, ChronoUnit unit) {
        this.code = code;
        this.item = item;
        this.unit = unit;
    }

    public TechParamCode code() {
        return code;
    }

    /** 子项名；不分子项的参数为 null。 */
    public String item() {
        return item;
    }

    /** 时长类的单位；次数 / 轮数为 null。 */
    public ChronoUnit unit() {
        return unit;
    }

    /** 该参数是否可经 API-398 覆盖。 */
    public static boolean overridable(TechParamCode code) {
        for (TechParamOverride value : values()) {
            if (value.code == code) {
                return true;
            }
        }
        return false;
    }

    /** 该参数是否分子项（P-10、P-11）。 */
    public static boolean hasItems(TechParamCode code) {
        return code == TechParamCode.P10 || code == TechParamCode.P11;
    }

    /** 省略 {@code item} 时的缺省子项：只有 P-11（{@code lock_duration}）有，P-10 必须指定。 */
    public static Optional<TechParamOverride> defaultItem(TechParamCode code) {
        return code == TechParamCode.P11 ? Optional.of(P11_LOCK_DURATION) : Optional.empty();
    }

    /** 按参数与子项名查找（子项名区分大小写）；不分子项的参数传 null。 */
    public static Optional<TechParamOverride> find(TechParamCode code, String item) {
        for (TechParamOverride value : values()) {
            if (value.code == code && Objects.equals(value.item, item)) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
