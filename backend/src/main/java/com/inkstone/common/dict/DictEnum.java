package com.inkstone.common.dict;

import java.util.Map;

/**
 * 字典枚举（database.md 第 5 节）：编码 + 中文名。编码即接口与数据库中的取值，缺省为常量名；
 * 声明顺序即展示顺序。
 */
public interface DictEnum {

    /** 中文名（database.md 第 5 节「中文名」列）。 */
    String label();

    /** 编码；缺省为常量名，编码不是合法 Java 标识符时覆盖（如业务参数 {@code P-01}）。 */
    default String code() {
        return ((Enum<?>) this).name();
    }

    /** 公共字典（API-395）的附加展示文字；没有时为空。 */
    default Map<String, Object> extra() {
        return Map.of();
    }
}
