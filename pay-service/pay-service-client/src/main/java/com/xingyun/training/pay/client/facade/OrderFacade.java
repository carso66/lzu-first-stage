package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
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

    // W3 本轮第 2 步将原有接口的路径、参数名和分页默认值改为引用常量。
    // 按 SKU 和数量下单，返回服务端计价后的订单与成交快照。
    @PostMapping(PayApiConstants.ORDER_BASE)
    ApiResponse<OrderResponse> create(@RequestBody CreateOrderRequest request);

    // 查询当前买家的订单及成交明细。
    @GetMapping(PayApiConstants.ORDER_DETAIL)
    ApiResponse<OrderResponse> detail(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo);

    // 分页查询当前买家的订单，允许省略状态筛选。
    @GetMapping(PayApiConstants.ORDER_PAGE)
    ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status);

    // 取消待支付订单的选修契约。
    @PostMapping(PayApiConstants.ORDER_CANCEL)
    ApiResponse<Void> cancel(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo);
}
