package com.xingyun.training.user.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p> @description MyBatis Mapper。
 *
 * @author : 训练项目组，
 * @date : 2026-11-28
 **/
@Mapper
public interface AccountMapper extends BaseMapper<AccountPO> {
}
