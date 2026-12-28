package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * order_item 单表空 Mapper，不在 SQL 中联查订单或商品。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemPO> {
}
