package com.inkstone.account.service;

import com.inkstone.account.domain.Ops;

/** 运营登录成功。 */
public record OpsLogin(Ops ops, OpenedSession session) {}
