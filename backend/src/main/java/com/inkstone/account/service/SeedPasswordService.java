package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.Ops;
import com.inkstone.account.mapper.MerchantMapper;
import com.inkstone.account.mapper.OpsMapper;
import com.inkstone.common.text.CodePoints;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * 种子账号初始密码（database.md 8.1「密码不入库、不入文档」）：启动时若配置了 {@code INKSTONE_BOOTSTRAP_OPS_PASSWORD} /
 * {@code INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD}，只对种子账号中 {@code password_hash IS NULL} 的写入 BCrypt 哈希，已有密码不覆盖；未配置（或为
 * 空白）则跳过。测试环境重置（API-397 第 5 步）后由 {@link SeedPasswordResetListener} 重跑同一例程。
 *
 * <ul>
 *   <li>运营：{@code acc_ops} 全部来自 base 种子，没有创建入口，按表处理；
 *   <li>商家：只处理 demo 种子的预置商家（{@link #SEED_MERCHANT_PHONES}），入驻注册的账号即使密码为空也不写入，不能用团队共知的初始密码登录。
 * </ul>
 *
 * <p>配置的密码必须能在登录页输入：不超过登录接口的长度上限（运营 32 个字、商家 64 个字，按码点，API-022 / 019）、首尾不含空白、UTF-8 不超过
 * 72 字节（BCrypt 上限）；否则 Bean 创建失败、应用不启动（异常与日志不含密码）。每个账号单独加盐；日志只记账号数。
 */
@Service
@Profile({"dev", "test", "demo"})
public class SeedPasswordService implements ApplicationRunner {

    /** demo 种子的预置商家手机号（{@code db/seed/demo/R__demo_01_merchant_shop.sql}，database.md 8.1）。 */
    static final List<String> SEED_MERCHANT_PHONES = List.of("13800000101", "13800000102");

    static final String OPS_PASSWORD_KEY = "INKSTONE_BOOTSTRAP_OPS_PASSWORD";
    static final String MERCHANT_PASSWORD_KEY = "INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD";

    /** 运营 / 商家登录接口的密码长度上限（码点，API-022 / 019）。 */
    static final int OPS_PASSWORD_MAX_LENGTH = 32;

    static final int MERCHANT_PASSWORD_MAX_LENGTH = 64;

    private static final Logger log = LoggerFactory.getLogger(SeedPasswordService.class);

    private final OpsMapper opsMapper;
    private final MerchantMapper merchantMapper;
    private final PasswordHasher passwordHasher;
    private final Clock clock;
    private final String opsPassword;
    private final String merchantPassword;

    SeedPasswordService(
            OpsMapper opsMapper,
            MerchantMapper merchantMapper,
            PasswordHasher passwordHasher,
            Clock clock,
            @Value("${INKSTONE_BOOTSTRAP_OPS_PASSWORD:}") String opsPassword,
            @Value("${INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD:}") String merchantPassword) {
        this.opsMapper = opsMapper;
        this.merchantMapper = merchantMapper;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
        this.opsPassword = validated(OPS_PASSWORD_KEY, opsPassword, OPS_PASSWORD_MAX_LENGTH);
        this.merchantPassword = validated(MERCHANT_PASSWORD_KEY, merchantPassword, MERCHANT_PASSWORD_MAX_LENGTH);
    }

    @Override
    public void run(ApplicationArguments args) {
        writeMissing();
    }

    /** 为尚未设置密码的种子运营 / 商家账号写入初始密码；可重复执行。 */
    public void writeMissing() {
        int ops = 0;
        if (!opsPassword.isBlank()) {
            for (Ops account : opsMapper.selectList(new LambdaQueryWrapper<Ops>().isNull(Ops::getPasswordHash))) {
                ops += opsMapper.update(new LambdaUpdateWrapper<Ops>()
                        .set(Ops::getPasswordHash, passwordHasher.hash(opsPassword))
                        .set(Ops::getUpdatedAt, LocalDateTime.now(clock))
                        .eq(Ops::getId, account.getId())
                        .isNull(Ops::getPasswordHash));
            }
        }
        int merchants = 0;
        if (!merchantPassword.isBlank()) {
            for (Merchant account : merchantMapper.selectList(new LambdaQueryWrapper<Merchant>()
                    .in(Merchant::getPhone, SEED_MERCHANT_PHONES)
                    .isNull(Merchant::getPasswordHash))) {
                merchants += merchantMapper.update(new LambdaUpdateWrapper<Merchant>()
                        .set(Merchant::getPasswordHash, passwordHasher.hash(merchantPassword))
                        .set(Merchant::getUpdatedAt, LocalDateTime.now(clock))
                        .eq(Merchant::getId, account.getId())
                        .isNull(Merchant::getPasswordHash));
            }
        }
        log.info(
                "seed account passwords: ops written={} (configured={}), merchants written={} (configured={})",
                ops,
                !opsPassword.isBlank(),
                merchants,
                !merchantPassword.isBlank());
    }

    /**
     * 空白视为未配置；否则校验能否在登录页输入。
     *
     * @throws IllegalStateException 配置不合要求（消息只含配置项名与规则，不含密码）
     */
    private static String validated(String key, String password, int maxLength) {
        if (password.isBlank()) {
            return password;
        }
        if (!password.equals(CodePoints.strip(password))) {
            throw new IllegalStateException(key + " must not start or end with whitespace");
        }
        if (CodePoints.length(password) > maxLength) {
            throw new IllegalStateException(key + " must be at most " + maxLength + " characters (login limit)");
        }
        if (!PasswordHasher.fitsBcrypt(password)) {
            throw new IllegalStateException(key + " must be at most " + PasswordHasher.MAX_BYTES + " bytes in UTF-8");
        }
        return password;
    }
}
