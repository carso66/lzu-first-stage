package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description Facade 实现，暴露 HTTP/Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@RestController
public class OrderFacadeImpl implements OrderFacade {

    private static final String TODO = "TODO: W3 实现支付域";

    /** 接收下单请求。 */
    @Override
    public ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        throw new UnsupportedOperationException(TODO + " - 下单");
    }

    /** 接收按订单号查询详情的请求。 */
    @Override
    public ApiResponse<OrderResponse> detail(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo) {
        throw new UnsupportedOperationException(TODO + " - 订单详情");
    }

    /** 接收订单分页请求。 */
    @Override
    public ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status) {
        throw new UnsupportedOperationException(TODO + " - 订单分页");
    }

    /** 接收取消订单的请求。 */
    @Override
    public ApiResponse<Void> cancel(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo) {
        throw new UnsupportedOperationException(TODO + " - 取消订单");
    }
}
