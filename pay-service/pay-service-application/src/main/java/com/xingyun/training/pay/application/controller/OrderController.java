package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.OrderRequestConverter;
import com.xingyun.training.pay.application.converter.OrderVOConverter;
import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 订单 HTTP 入口：@Valid 校验 + VO↔Request/Response 转换，零业务逻辑。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Tag(name = "订单接口", description = "创建订单、查询订单详情、分页查询订单与取消订单")
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderFacade orderFacade;

    public OrderController(OrderFacade orderFacade) {
        this.orderFacade = orderFacade;
    }

    /** 创建订单。 */
    @Operation(summary = "创建订单", description = "需携带 Bearer Token，提交 SKU 列表创建订单并同步扣减库存")
    @PostMapping
    public ApiResponse<OrderResponseVO> create(@Valid @RequestBody CreateOrderRequestVO vo) {
        OrderResponse response = orderFacade.create(OrderRequestConverter.INSTANCE.toRequest(vo)).getData();
        return ApiResponse.success(OrderVOConverter.INSTANCE.toVO(response));
    }

    /** 按订单号查询详情。 */
    @Operation(summary = "查询订单详情", description = "需携带 Bearer Token，按订单号查询订单详情")
    @GetMapping("/{orderNo}")
    public ApiResponse<OrderResponseVO> detail(
            @Parameter(description = "订单号", example = "O1700000000000001")
            @PathVariable("orderNo") String orderNo) {
        return ApiResponse.success(OrderVOConverter.INSTANCE.toVO(orderFacade.detail(orderNo).getData()));
    }

    /** 分页查询订单。 */
    @Operation(summary = "分页查询订单", description = "需携带 Bearer Token，按买家与状态分页查询订单")
    @GetMapping("/page")
    public ApiResponse<PageResult<OrderResponseVO>> page(
            @Parameter(description = "页码（从 1 开始）", example = "1")
            @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(name = "size", defaultValue = "10") int size,
            @Parameter(description = "订单状态（CREATED/PAID/CANCELLED，可选）")
            @RequestParam(name = "status", required = false) String status) {
        PageResult<OrderResponse> data = orderFacade.page(page, size, status).getData();
        List<OrderResponseVO> list = data.getList().stream().map(OrderVOConverter.INSTANCE::toVO).toList();
        return ApiResponse.success(PageResult.of(list, data.getTotal(), data.getPage(), data.getSize()));
    }

    /** 取消订单。 */
    @Operation(summary = "取消订单", description = "需携带 Bearer Token，取消指定订单并回补库存")
    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<Void> cancel(
            @Parameter(description = "订单号", example = "O1700000000000001")
            @PathVariable("orderNo") String orderNo) {
        return orderFacade.cancel(orderNo);
    }
}
