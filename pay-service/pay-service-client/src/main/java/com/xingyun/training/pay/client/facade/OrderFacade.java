package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * <p> @description 订单对外 Facade：下单/查询/取消。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "pay-service", contextId = "orderFacade")
public interface OrderFacade {

    @PostMapping("/api/orders")
    ApiResponse<OrderResponse> create(@RequestBody CreateOrderRequest request);

    @GetMapping("/api/orders/{orderNo}")
    ApiResponse<OrderResponse> detail(@PathVariable("orderNo") String orderNo);

    @GetMapping("/api/orders/page")
    ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "status", required = false) String status);

    @PostMapping("/api/orders/{orderNo}/cancel")
    ApiResponse<Void> cancel(@PathVariable("orderNo") String orderNo);
}
