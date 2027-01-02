package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import org.springframework.stereotype.Service;

/**
 * <p> @description 订单域门面实现：单聚合原子能力组合。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class OrderDomainFacadeImpl implements OrderDomainFacade {

    private final OrderRepository orderRepository;

    public OrderDomainFacadeImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Order createOrder(Order order) {
        return orderRepository.save(order);
    }

    @Override
    public Order getOrder(String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.ORDER_NOT_FOUND));
    }

    @Override
    public boolean markPaid(String orderNo) {
        Order order = getOrder(orderNo);
        OrderDomainService.assertCanPay(order);
        boolean updated = orderRepository.updateStatus(orderNo, OrderStatus.CREATED, OrderStatus.PAID);
        if (!updated) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
        return true;
    }

    @Override
    public boolean cancel(String orderNo) {
        Order order = getOrder(orderNo);
        OrderDomainService.assertCanCancel(order);
        boolean updated = orderRepository.updateStatus(orderNo, OrderStatus.CREATED, OrderStatus.CANCELLED);
        if (!updated) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
        return true;
    }
}
