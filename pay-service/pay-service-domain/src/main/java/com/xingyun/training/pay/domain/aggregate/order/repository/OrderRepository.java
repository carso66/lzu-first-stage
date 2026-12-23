package com.xingyun.training.pay.domain.aggregate.order.repository;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

import java.util.Optional;

/**
 * <p> @description 订单仓储接口。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface OrderRepository {

    /** 按订单号查询，缺失时返回 Optional.empty()。 */
    Optional<Order> findByOrderNo(String orderNo);

    /** 按买家和状态分页查询，无数据时返回空列表。 */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatusEnum status);

    /** 仅新增聚合并回填自增主键。 */
    Order save(Order order);

    /** 按订单号更新状态，后续仓储实现步骤完善条件更新契约。 */
    void updateStatus(String orderNo, OrderStatusEnum status);
}
