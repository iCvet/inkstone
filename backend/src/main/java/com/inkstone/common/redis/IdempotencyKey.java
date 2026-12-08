package com.inkstone.common.redis;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 请求头 {@code Idempotency-Key} 的值（api.md 1.8，UUID，统一转小写）。
 *
 * <p><b>使用方式（T-006 定）</b>：只有 API-148 / 231 / 237 / 271 / 303 的 controller 方法声明一个 {@code IdempotencyKey} 类型的参数，
 * 由 {@link IdempotencyKeyArgumentResolver} 读取并校验该头（缺失 → 40001 {@code REQUIRED}，不是 UUID → 40001 {@code INVALID}，
 * {@code field} 均为 {@code Idempotency-Key}），再交给 {@link IdempotentExecutor}。没有声明该参数的接口不读取、不校验、不占位，
 * 带任意该头都照常处理；<b>禁止</b>用全局过滤器 / 拦截器处理该头（coding-standards 6-1）。新增使用方须先在分册参数表与 api.md 1.8
 * 登记。
 *
 * <pre>{@code
 * @PostMapping("/orders/{order_no}/payments")
 * PaymentStart pay(@PathVariable("order_no") String orderNo, IdempotencyKey idempotencyKey, ...) { ... }
 * }</pre>
 */
public record IdempotencyKey(String value) {

    /** 请求头名，也是 40001 的 {@code field}。 */
    public static final String HEADER = "Idempotency-Key";

    private static final Pattern UUID =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public IdempotencyKey {
        if (value == null || !UUID.matcher(value).matches()) {
            throw new IllegalArgumentException("Idempotency-Key must be a UUID");
        }
        value = value.toLowerCase(Locale.ROOT);
    }

    /**
     * 按 api.md 1.8 校验请求头原值。
     *
     * @throws BizException 40001，{@code field=Idempotency-Key}：缺失或空白为 {@code REQUIRED}，不是 UUID 为 {@code INVALID}
     */
    public static IdempotencyKey parse(String header) {
        if (header == null || header.isBlank()) {
            throw BizException.invalidField(HEADER, FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
        if (!UUID.matcher(header).matches()) {
            throw BizException.invalidField(HEADER, FieldErrorItem.INVALID, FieldErrorItem.MESSAGE_INVALID);
        }
        return new IdempotencyKey(header);
    }
}
