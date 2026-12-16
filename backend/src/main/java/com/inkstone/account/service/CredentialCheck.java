package com.inkstone.account.service;

import com.inkstone.common.error.ErrorCode;

/** {@link LoginGuardService#attempt} 中一次凭证校验的结果。 */
public sealed interface CredentialCheck<T> {

    /** 凭证正确且登录写入已完成。 */
    record Passed<T>(T value) implements CredentialCheck<T> {}

    /** 凭证错误，计 1 次失败。 */
    record Failed<T>(ErrorCode errorCode) implements CredentialCheck<T> {}
}
