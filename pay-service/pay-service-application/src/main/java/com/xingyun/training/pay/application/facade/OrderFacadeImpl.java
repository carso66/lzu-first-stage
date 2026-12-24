package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.PageResult;
import org.springframework.stereotype.Service;

/**
 * 订单 client 门面实现：只把调用委托给订单写/读用例，不承载 HTTP 映射或业务规则。
 *
 * <p>HTTP 入口在 {@code OrderController} 中只做绑定、校验和 VO 转换；
 * 本类同时可供本服务或 Feign 调用方按 client 契约使用。</p>
 */
@Service
public class OrderFacadeImpl implements OrderFacade {

    private final OrderCmdFacade orderCmdFacade;
    private final OrderQueryFacade orderQueryFacade;

    /** 注入订单写用例和读用例门面。 */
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
    public ApiResponse<PageResult<OrderResponse>> page(
            int page, int size, String status) {
        return ApiResponse.success(orderQueryFacade.page(page, size, status));
    }

    @Override
    public ApiResponse<Void> cancel(String orderNo) {
        // 取消订单是方案明确不做且 Controller 不映射的选修接口，保留签名但不得宣称可用。
        throw new UnsupportedOperationException("取消订单为选修功能，本轮不开放");
    }
}
