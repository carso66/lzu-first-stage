package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import jakarta.validation.Valid;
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
@FeignClient(name = PayApiConstants.SERVICE_NAME, contextId = "orderFacade")
public interface OrderFacade {

    /** 创建订单，客户端只提交 SKU 和数量，身份及计价由服务端确定。 */
    @PostMapping(PayApiConstants.ORDERS)
    ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request);

    /** 查询本人订单，返回保存的商品快照。 */
    @GetMapping(PayApiConstants.ORDER_DETAIL)
    ApiResponse<OrderResponse> detail(@PathVariable("orderNo") String orderNo);

    /** 分页查询当前买家的订单；状态可选，参数在内部封装为 OrderPageRequest。 */
    @GetMapping(PayApiConstants.ORDER_PAGE)
    ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = "page", defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = "size", defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = "status", required = false) String status);

    /** 取消本人待支付订单，课程选修；正式实现须处理库存回补。 */
    @PostMapping(PayApiConstants.ORDER_CANCEL)
    ApiResponse<Void> cancel(@PathVariable("orderNo") String orderNo);
}
