package com.inkstone.common.dict;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import java.util.Optional;

/** 枚举入参的白名单转换（R1、coding-standards 6-2）：严格按编码匹配，不忽略大小写、不接受下标。 */
public final class DictEnums {

    private DictEnums() {}

    /** 按编码查找；不存在时为空。 */
    public static <E extends Enum<E> & DictEnum> Optional<E> find(Class<E> type, String code) {
        if (code == null) {
            return Optional.empty();
        }
        for (E constant : type.getEnumConstants()) {
            if (constant.code().equals(code)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /**
     * 请求入参的严格转换：缺失或空白 → 40001 {@code REQUIRED}；不在白名单 → 40001 {@code INVALID_ENUM}。
     * 分册另有专用码的（如取消原因 18001）由调用方先行处理。
     */
    public static <E extends Enum<E> & DictEnum> E fromCode(Class<E> type, String code, String field) {
        if (code == null || code.isBlank()) {
            throw BizException.invalidField(field, FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED);
        }
        return find(type, code)
                .orElseThrow(() ->
                        BizException.invalidField(field, FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID));
    }
}
