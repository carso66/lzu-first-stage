package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.converter.OrderConverter;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 按当前买家账号读取订单及历史成交快照。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class OrderQueryFacadeImpl implements OrderQueryFacade {

    private final OrderDomainFacade orderDomainFacade;

    /** 查询当前账号的订单详情。 */
    @Override
    public OrderResponse detail(String orderNo) {
        Long accountId = UserContextHolder.requireBuyer().getAccountId();
        if (orderNo == null || orderNo.isBlank()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        return OrderConverter.INSTANCE.toResponse(orderDomainFacade.getByOrderNoAndAccountId(orderNo, accountId));
    }

    /** 查询当前账号的订单分页，并保留总数与分页参数。 */
    @Override
    public PageResult<OrderResponse> page(int page, int size, String status) {
        Long accountId = UserContextHolder.requireBuyer().getAccountId();
        OrderStatusEnum filter = status == null ? null : OrderStatusEnum.from(status);
        PageResult<Order> result = orderDomainFacade.page(accountId, page, size, filter);
        return PageResult.of(result.getList().stream().map(OrderConverter.INSTANCE::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize());
    }
}
