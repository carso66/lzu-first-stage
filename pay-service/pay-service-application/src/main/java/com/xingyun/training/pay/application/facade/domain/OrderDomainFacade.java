package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.domain.aggregate.order.root.Order;

/**
 * <p> @description 订单域门面：单聚合原子能力组合。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface OrderDomainFacade {

    Order createOrder(Order order);

    Order getOrder(String orderNo);

    boolean markPaid(String orderNo);

    boolean cancel(String orderNo);
}
