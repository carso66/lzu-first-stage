package com.xingyun.training.pay.infrastructure.repository.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * payment 表 Mapper（空接口）。
 *
 * <p>继承 {@link BaseMapper} 获得单表增删改查能力，本步不写任何自定义 SQL。
 * 行锁查询、条件更新 SQL 以及 {@code @MapperScan} 装配留到第 7 步实现。
 */
@Mapper
public interface PaymentMapper extends BaseMapper<PaymentPO> {
}
