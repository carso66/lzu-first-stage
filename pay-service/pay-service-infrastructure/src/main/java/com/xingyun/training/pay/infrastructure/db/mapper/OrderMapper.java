package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p> @description 订单表 Mapper。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper
public interface OrderMapper extends BaseMapper<OrderPO> {
}
