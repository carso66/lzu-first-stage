package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description Facade 实现，暴露 HTTP/Feign 契约。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@RestController
public class OrderFacadeImpl implements OrderFacade {

    private static final String TODO = "TODO: W3 实现支付域";

    @Override
    public ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        throw new UnsupportedOperationException(TODO + " - 下单");
    }

    @Override
    public ApiResponse<OrderResponse> detail(@PathVariable("orderNo") String orderNo) {
        throw new UnsupportedOperationException(TODO + " - 订单详情");
    }

    @Override
    public ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "status", required = false) String status) {
        throw new UnsupportedOperationException(TODO + " - 订单分页");
    }

    @Override
    public ApiResponse<Void> cancel(@PathVariable("orderNo") String orderNo) {
        throw new UnsupportedOperationException(TODO + " - 取消订单");
    }
}
