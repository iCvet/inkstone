package com.inkstone.common.mask;

import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 手机号与地址脱敏（NFR-008、ux-spec 6.7、api.md 1.13）与日志脱敏（coding-standards 4.2）。哪个端、哪个场景脱敏由组装层决定，
 * 这里只提供统一格式；前端 shared 的 {@code maskPhone} / {@code formatRegion} 与此同一口径。
 */
public final class Masks {

    /** 日志中代替令牌、验证码、密码、密钥等值的占位文字。 */
    public static final String REDACTED = "[REDACTED]";

    private static final Pattern PHONE = Pattern.compile("\\d{11}");
    private static final String PHONE_HIDDEN = "****";

    private Masks() {}

    /**
     * 手机号脱敏为「前 3 位 + **** + 后 4 位」（{@code 138****0001}）；不是 11 位数字的值整体遮蔽为 {@code ****}，不泄露任何一位；
     * {@code null} 返回 {@code null}。
     */
    public static String phone(String phone) {
        if (phone == null) {
            return null;
        }
        if (!PHONE.matcher(phone).matches()) {
            return PHONE_HIDDEN;
        }
        return phone.substring(0, 3) + PHONE_HIDDEN + phone.substring(7);
    }

    /** 地址只到区县：「广东省 肇庆市 端州区」（ux-spec 6.7），不含详细地址；空的部分跳过。 */
    public static String region(String provinceName, String cityName, String districtName) {
        return Stream.of(provinceName, cityName, districtName)
                .filter(Objects::nonNull)
                .filter(name -> !name.isBlank())
                .collect(Collectors.joining(" "));
    }

    /**
     * 日志脱敏：令牌、验证码、密码、密钥、签名等一律不写原值（coding-standards 4.2），日志中只说明「有 / 无」。
     *
     * @return 值为 {@code null} 时 {@code null}，否则 {@link #REDACTED}
     */
    public static String secret(Object value) {
        return value == null ? null : REDACTED;
    }
}
