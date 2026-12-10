package com.inkstone.common.audit;

import java.util.Objects;

/**
 * 操作日志的操作人（database.md 4.48、ux-spec 6.17）：类型、账号 ID 与写入 {@code operator_name} 的展示名快照。只经静态工厂构造，展示名按
 * 6.17 统一写法生成：「买家（{昵称}）」「申请人（{申请的店铺名}）」「{店铺名}」「运营管理员（{账号}）」「系统」。
 *
 * @param type 操作人类型（database.md 5.1）
 * @param id 账号 ID；{@code SYSTEM} 为 null
 * @param displayName 展示名快照
 */
public record Operator(OperatorType type, Long id, String displayName) {

    static final String BUYER_PREFIX = "买家（";
    static final String APPLICANT_PREFIX = "申请人（";
    static final String OPS_PREFIX = "运营管理员（";
    static final String SUFFIX = "）";
    static final String SYSTEM_NAME = "系统";

    /** {@code sys_operation_log.operator_name} 为 VARCHAR(50)：展示名按码点不超过 50（database.md 4.48）。 */
    public static final int DISPLAY_NAME_MAX_LENGTH = 50;

    private static final Operator SYSTEM = new Operator(OperatorType.SYSTEM, null, SYSTEM_NAME);

    public Operator {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(displayName, "displayName");
        if ((type == OperatorType.SYSTEM) != (id == null)) {
            throw new IllegalArgumentException("operator id must be null only for SYSTEM");
        }
        if (displayName.codePointCount(0, displayName.length()) > DISPLAY_NAME_MAX_LENGTH) {
            throw new IllegalArgumentException("operator display name exceeds " + DISPLAY_NAME_MAX_LENGTH);
        }
    }

    /** 买家：「买家（砚友0001）」。 */
    public static Operator buyer(long buyerId, String nickname) {
        return new Operator(OperatorType.BUYER, buyerId, BUYER_PREFIX + requireName(nickname) + SUFFIX);
    }

    /** 入驻申请人（审核通过前）：「申请人（歙韵堂）」。 */
    public static Operator applicant(long merchantId, String appliedShopName) {
        return new Operator(
                OperatorType.MERCHANT, merchantId, APPLICANT_PREFIX + requireName(appliedShopName) + SUFFIX);
    }

    /** 商家：店铺名本身，如「墨石斋」。 */
    public static Operator merchant(long merchantId, String shopName) {
        return new Operator(OperatorType.MERCHANT, merchantId, requireName(shopName));
    }

    /** 运营：「运营管理员（admin）」。 */
    public static Operator ops(long opsId, String account) {
        return new Operator(OperatorType.OPS, opsId, OPS_PREFIX + requireName(account) + SUFFIX);
    }

    /** 系统自动处理：「系统」。 */
    public static Operator system() {
        return SYSTEM;
    }

    /**
     * 从展示名快照取回名称本身（{@code OperationRecord.operator_name}，database.md 4.48 取回规则）：{@code BUYER} / {@code OPS} 去掉恰好一层
     * 「买家（…）」/「运营管理员（…）」；{@code MERCHANT} 仅当动作为 {@code APPLICATION_SUBMIT} / {@code APPLICATION_WITHDRAW}（申请人发起）
     * 时去掉一层「申请人（…）」，其余原样即店铺名；{@code SYSTEM} 为 null。按动作判定，不按名称文字猜测身份。
     */
    public static String nameOf(OperatorType type, OperationAction action, String displayName) {
        return switch (type) {
            case SYSTEM -> null;
            case BUYER -> strip(displayName, BUYER_PREFIX);
            case OPS -> strip(displayName, OPS_PREFIX);
            case MERCHANT -> isApplicantAction(action) ? strip(displayName, APPLICANT_PREFIX) : displayName;
        };
    }

    /** 由申请人（审核通过前的商家）发起、展示名为「申请人（…）」的动作（api/system.md 4.3）。 */
    public static boolean isApplicantAction(OperationAction action) {
        return action == OperationAction.APPLICATION_SUBMIT || action == OperationAction.APPLICATION_WITHDRAW;
    }

    private static String strip(String displayName, String prefix) {
        if (displayName.startsWith(prefix) && displayName.endsWith(SUFFIX)) {
            return displayName.substring(prefix.length(), displayName.length() - SUFFIX.length());
        }
        return displayName;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("operator name must not be blank");
        }
        return name;
    }
}
