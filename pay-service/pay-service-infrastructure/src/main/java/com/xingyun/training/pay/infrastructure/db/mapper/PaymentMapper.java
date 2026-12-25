package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付单表的 MyBatis-Plus Mapper。
 * <p>W3 本轮第 5 步新增，沿用 BaseMapper 的单表操作。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Mapper
public interface PaymentMapper extends BaseMapper<PaymentPO> {
}
