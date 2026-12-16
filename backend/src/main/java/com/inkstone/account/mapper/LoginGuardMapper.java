package com.inkstone.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkstone.account.domain.LoginGuard;
import org.apache.ibatis.annotations.Mapper;

/** {@code acc_login_guard} 数据访问。 */
@Mapper
public interface LoginGuardMapper extends BaseMapper<LoginGuard> {}
