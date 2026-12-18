package com.inkstone.support;

/**
 * 集成测试中种子运营 / 商家账号（base / demo 种子，database.md 8.1）的初始密码：经与环境变量同名的属性提供给启动与重置时的初始密码写入例程。
 * 只在测试中使用的虚构值，与任何环境的真实口令无关。
 */
public final class SeedAccounts {

    public static final String OPS_PASSWORD = "it-ops-Pass#1";
    public static final String MERCHANT_PASSWORD = "it-merchant-Pass#1";

    /** 用于 {@code @TestPropertySource(properties = ...)}。 */
    public static final String OPS_PASSWORD_PROPERTY = "INKSTONE_BOOTSTRAP_OPS_PASSWORD=" + OPS_PASSWORD;

    public static final String MERCHANT_PASSWORD_PROPERTY = "INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD=" + MERCHANT_PASSWORD;

    /** base 种子运营账号。 */
    public static final String OPS_ADMIN = "admin";

    /** demo 种子商家账号：店铺「墨石斋」。 */
    public static final String MERCHANT_MOSHIZHAI = "13800000101";

    /** demo 种子商家账号：店铺「青石居」。 */
    public static final String MERCHANT_QINGSHIJU = "13800000102";

    private SeedAccounts() {}
}
