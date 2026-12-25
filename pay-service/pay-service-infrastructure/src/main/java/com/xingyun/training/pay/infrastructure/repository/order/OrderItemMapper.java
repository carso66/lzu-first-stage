package com.xingyun.training.pay.infrastructure.repository.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * order_item 表 Mapper（空接口）。
 *
 * <p>继承 {@link BaseMapper} 获得单表增删改查能力；本步只声明接口，
 * 批量写入/按订单号查询等调用留到第 7 步仓储实现中完成。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemPO> {
}
