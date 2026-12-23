package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * <p> @description 订单对外 HTTP 与 Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@FeignClient(name = "pay-service", contextId = "orderFacade")
public interface OrderFacade {

    /** 按购买清单下单，由服务端计价并保存商品快照。 */
    @PostMapping(PayApiConstants.ORDER_CREATE)
    ApiResponse<OrderResponse> create(@RequestBody CreateOrderRequest request);

    /** 查询当前账号的订单详情及商品快照。 */
    @GetMapping(PayApiConstants.ORDER_DETAIL)
    ApiResponse<OrderResponse> detail(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo);

    /** 分页查询当前账号的订单。页码和每页条数须为正整数，状态可省略。 */
    @GetMapping(PayApiConstants.ORDER_PAGE)
    ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status);

    /** 取消当前账号的待支付订单。成功时响应数据为空。 */
    @PostMapping(PayApiConstants.ORDER_CANCEL)
    ApiResponse<Void> cancel(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo);
}
