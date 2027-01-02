package com.xingyun.training.pay.domain.aggregate.order.repository;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

import java.util.Optional;

/**
 * <p> @description 订单仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface OrderRepository {
    Optional<Order> findByOrderNo(String orderNo);

    PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status);

    Order save(Order order);

    boolean updateStatus(String orderNo, OrderStatus from, OrderStatus to);
}
