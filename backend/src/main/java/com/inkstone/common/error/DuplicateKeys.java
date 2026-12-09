package com.inkstone.common.error;

import org.springframework.dao.DuplicateKeyException;

/** 唯一约束冲突的判定：按 MySQL 冲突信息中的索引名区分撞上的是哪个唯一约束（发号重试、消费幂等共用）。 */
public final class DuplicateKeys {

    private DuplicateKeys() {}

    /**
     * 冲突是否发生在指定唯一索引上。MySQL 8 的冲突信息为 {@code Duplicate entry '<值>' for key 'trd_order.uk_trd_order_order_no'}
     * （8.0.19 起带表名），也兼容不带表名的写法。冲突的值可能来自用户输入，因此只取<b>最后一个</b> {@code for key '} 之后、结尾
     * {@code '} 之前的索引名精确比较（CR-T-006 建议 17），值中含索引名时不误判。
     *
     * @param uniqueIndex 唯一索引名（schema.sql，如 {@code uk_trd_order_order_no}）
     */
    public static boolean isOnIndex(DuplicateKeyException e, String uniqueIndex) {
        String message = e.getMostSpecificCause().getMessage();
        if (message == null) {
            return false;
        }
        String marker = "for key '";
        int start = message.lastIndexOf(marker);
        int end = message.lastIndexOf('\'');
        if (start < 0 || end < start + marker.length()) {
            return false;
        }
        String index = message.substring(start + marker.length(), end);
        return index.equals(uniqueIndex) || index.endsWith("." + uniqueIndex);
    }
}
