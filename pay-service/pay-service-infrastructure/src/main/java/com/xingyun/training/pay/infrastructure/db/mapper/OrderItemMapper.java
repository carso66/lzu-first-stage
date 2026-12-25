package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p> @description OrderItem 单表持久化 Mapper。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemPO> {
}
