package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 将订单客户端契约委托给订单写入与查询门面。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class OrderFacadeImpl implements OrderFacade {

    private final OrderCmdFacade orderCmdFacade;
    private final OrderQueryFacade orderQueryFacade;

    /** 创建订单。 */
    @Override
    public ApiResponse<OrderResponse> create(CreateOrderRequest request) {
        return ResponseUtil.success(orderCmdFacade.create(request));
    }

    /** 查询订单详情。 */
    @Override
    public ApiResponse<OrderResponse> detail(String orderNo) {
        return ResponseUtil.success(orderQueryFacade.detail(orderNo));
    }

    /** 分页查询当前买家的订单。 */
    @Override
    public ApiResponse<PageResult<OrderResponse>> page(int page, int size, String status) {
        return ResponseUtil.success(orderQueryFacade.page(page, size, status));
    }

    /** 取消待支付订单。 */
    @Override
    public ApiResponse<Void> cancel(String orderNo) {
        orderCmdFacade.cancel(orderNo);
        return ResponseUtil.success();
    }
}
