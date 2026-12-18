package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.domain.Ops;
import com.inkstone.account.mapper.OpsMapper;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.text.CodePoints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** 运营登录（REQ-002，API-022 / 024）：只有账号名 + 密码，没有注册、找回与验证码登录。 */
@Service
public class OpsAuthService {

    private static final Logger log = LoggerFactory.getLogger(OpsAuthService.class);

    private final LoginGuardService loginGuardService;
    private final SessionService sessionService;
    private final OpsMapper opsMapper;
    private final PasswordHasher passwordHasher;

    OpsAuthService(
            LoginGuardService loginGuardService,
            SessionService sessionService,
            OpsMapper opsMapper,
            PasswordHasher passwordHasher) {
        this.loginGuardService = loginGuardService;
        this.sessionService = sessionService;
        this.opsMapper = opsMapper;
        this.passwordHasher = passwordHasher;
    }

    /**
     * API-022 登录。账号不存在、未设置密码与密码错误一律 10009（用商家手机号登录同样），且耗时相近；每次失败计 1 次。
     *
     * @param username 账号名，长度已由请求校验（≤ 32 个字），去首尾空白后作为锁定计数的标识；按原样区分大小写
     * @throws BizException 10006 已锁定；10009 账号或密码错误
     */
    public OpsLogin login(String username, String password) {
        String loginKey = CodePoints.strip(username);
        OpsLogin login = loginGuardService.attempt(OperatorType.OPS, loginKey, () -> {
            Ops ops = opsMapper.selectOne(new LambdaQueryWrapper<Ops>().eq(Ops::getUsername, loginKey));
            // 库的排序规则不区分大小写与重音，账号名按原样比对
            if (ops != null && !ops.getUsername().equals(loginKey)) {
                ops = null;
            }
            if (!passwordHasher.matches(password, ops == null ? null : ops.getPasswordHash())) {
                return new CredentialCheck.Failed<>(ErrorCode.ACCOUNT_CREDENTIALS_WRONG);
            }
            OpenedSession session = sessionService.open(
                    OperatorType.OPS,
                    ops.getId(),
                    LoginMethod.PASSWORD,
                    false,
                    AdminSessions.VALIDITY,
                    AdminSessions.IDLE_TIMEOUT);
            return new CredentialCheck.Passed<>(new OpsLogin(ops, session));
        });
        log.info("ops logged in: opsId={}", login.ops().getId());
        return login;
    }

    /**
     * API-024 当前运营身份。
     *
     * @throws BizException 40101 会话对应的账号已不存在
     */
    public Ops currentOps(CurrentUser user) {
        Ops ops = opsMapper.selectById(user.accountId());
        if (ops == null) {
            throw BizException.of(ErrorCode.UNAUTHENTICATED);
        }
        return ops;
    }
}
