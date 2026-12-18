package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.Ops;
import com.inkstone.account.mapper.MerchantMapper;
import com.inkstone.account.mapper.OpsMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * 种子账号初始密码（database.md 8.1「密码不入库、不入文档」）：启动时若配置了 {@code INKSTONE_BOOTSTRAP_OPS_PASSWORD} /
 * {@code INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD}，只对 {@code password_hash IS NULL} 的运营 / 商家账号写入 BCrypt 哈希，已有密码不覆盖；
 * 未配置（或为空白）则跳过。测试环境重置（API-397 第 5 步）后由 {@link SeedPasswordResetListener} 重跑同一例程。
 *
 * <p>每个账号单独加盐；日志只记账号数，不记密码。
 */
@Service
@Profile({"dev", "test", "demo"})
public class SeedPasswordService implements ApplicationRunner {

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
        this.opsPassword = opsPassword;
        this.merchantPassword = merchantPassword;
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
            for (Merchant account :
                    merchantMapper.selectList(new LambdaQueryWrapper<Merchant>().isNull(Merchant::getPasswordHash))) {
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
}
