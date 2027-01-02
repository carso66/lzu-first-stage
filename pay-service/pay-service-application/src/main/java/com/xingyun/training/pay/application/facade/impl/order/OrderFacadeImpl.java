package com.xingyun.training.pay.application.facade.impl.order;

import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 订单 Facade 实现：只做编排，HTTP 入口在 OrderController。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class OrderFacadeImpl implements OrderFacade {

    private final OrderCmdFacade orderCmdFacade;
    private final OrderQueryFacade orderQueryFacade;

    public OrderFacadeImpl(OrderCmdFacade orderCmdFacade, OrderQueryFacade orderQueryFacade) {
        this.orderCmdFacade = orderCmdFacade;
        this.orderQueryFacade = orderQueryFacade;
    }

    @Override
    public ApiResponse<OrderResponse> create(CreateOrderRequest request) {
        return ApiResponse.success(orderCmdFacade.create(request));
    }

    @Override
    public ApiResponse<OrderResponse> detail(String orderNo) {
        return ApiResponse.success(orderQueryFacade.detail(orderNo));
    }

    @Override
    public ApiResponse<PageResult<OrderResponse>> page(int page, int size, String status) {
        return ApiResponse.success(orderQueryFacade.page(page, size, status));
    }

    @Override
    public ApiResponse<Void> cancel(String orderNo) {
        orderCmdFacade.cancel(orderNo);
        return ApiResponse.success();
    }
}
