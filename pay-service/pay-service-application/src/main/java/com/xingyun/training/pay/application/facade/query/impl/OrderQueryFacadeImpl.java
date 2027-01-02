package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.converter.OrderConverter;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 订单查询门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class OrderQueryFacadeImpl implements OrderQueryFacade {

    private static final String BUYER_ROLE = "BUYER";

    private final OrderDomainFacade orderDomainFacade;
    private final OrderRepository orderRepository;

    public OrderQueryFacadeImpl(OrderDomainFacade orderDomainFacade, OrderRepository orderRepository) {
        this.orderDomainFacade = orderDomainFacade;
        this.orderRepository = orderRepository;
    }

    @Override
    public OrderResponse detail(String orderNo) {
        Order order = orderDomainFacade.getOrder(orderNo);
        assertOwner(order);
        return OrderConverter.INSTANCE.toResponse(order);
    }

    @Override
    public PageResult<OrderResponse> page(int page, int size, String status) {
        LoginUser loginUser = requireBuyer();
        int resolvedPage = page < 1 ? PageConstants.DEFAULT_PAGE : page;
        int resolvedSize = size < 1 ? PageConstants.DEFAULT_SIZE : Math.min(size, PageConstants.MAX_SIZE);
        OrderStatus orderStatus = status == null || status.isBlank() ? null : OrderStatus.from(status);
        PageResult<Order> result = orderRepository.page(loginUser.getUserId(), resolvedPage, resolvedSize, orderStatus);
        List<OrderResponse> list = result.getList().stream().map(OrderConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }

    private LoginUser requireBuyer() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !BUYER_ROLE.equals(loginUser.getRole())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        return loginUser;
    }

    private void assertOwner(Order order) {
        LoginUser loginUser = requireBuyer();
        if (order.getBuyerId() == null || !order.getBuyerId().equals(loginUser.getUserId())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
    }
}
