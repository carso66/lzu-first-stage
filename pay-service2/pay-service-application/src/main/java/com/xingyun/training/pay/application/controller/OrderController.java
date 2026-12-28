package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.OrderRequestConverter;
import com.xingyun.training.pay.application.converter.OrderVOConverter;
import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 处理下单、订单查询与取消的 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@RestController
@RequiredArgsConstructor
@Tag(name = "订单")
public class OrderController {

    private final OrderFacade orderFacade;

    /** 提交购买清单。 */
    @Operation(summary = "创建订单", description = "按服务端价格计价并保存成交快照")
    @PostMapping(PayApiConstants.ORDER_CREATE)
    public ApiResponse<OrderResponseVO> create(@Valid @RequestBody CreateOrderRequestVO request) {
        var result = orderFacade.create(OrderRequestConverter.INSTANCE.toRequest(request));
        return ResponseUtil.success(OrderVOConverter.INSTANCE.toVO(result.getData()));
    }

    /** 查询订单详情与成交快照。 */
    @Operation(summary = "查询订单详情")
    @GetMapping(PayApiConstants.ORDER_DETAIL)
    public ApiResponse<OrderResponseVO> detail(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo) {
        var result = orderFacade.detail(orderNo);
        return ResponseUtil.success(OrderVOConverter.INSTANCE.toVO(result.getData()));
    }

    /** 分页查询当前买家的订单。 */
    @Operation(summary = "分页查询订单")
    @GetMapping(PayApiConstants.ORDER_PAGE)
    public ApiResponse<PageResult<OrderResponseVO>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status) {
        var result = orderFacade.page(page, size, status);
        return ResponseUtil.success(OrderVOConverter.INSTANCE.toPageVO(result.getData()));
    }

    /** 取消待支付订单。 */
    @Operation(summary = "取消订单")
    @PostMapping(PayApiConstants.ORDER_CANCEL)
    public ApiResponse<Void> cancel(@PathVariable(PayApiConstants.VAR_ORDER_NO) String orderNo) {
        return orderFacade.cancel(orderNo);
    }
}
