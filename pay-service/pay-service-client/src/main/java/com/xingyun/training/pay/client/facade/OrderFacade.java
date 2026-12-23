package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.PageResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 订单对外契约（供本服务 Controller 与外部 Feign 调用方共用）。
 *
 * <p>所有接口均需登录态（Bearer Token）；{@code detail} 仅本人可查，非本人返回 403
 * （FORBIDDEN）；{@code page} 仅返回当前买家自己的订单；{@code cancel} 为选修占位，
 * 本轮不开放。统一响应 {@link ApiResponse}：成功 code=0、HTTP 200。</p>
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "pay-service", contextId = "orderFacade")
public interface OrderFacade {

    /**
     * 创建订单（下单）。
     *
     * <p>请求只需商品明细（skuId + quantity）；商品名称、单价快照与订单总额
     * 全部由服务端查询商品域并计算，请求里传入的价格/总额字段不会被读取。
     * 参数校验失败返回 400（PARAM_ERROR）；当前买家不存在或已禁用返回 403；
     * 依赖（用户域/商品域）不可用返回 503（DEPENDENCY_UNAVAILABLE）。</p>
     *
     * @param request 下单请求，items 至少一个且逐项通过校验
     * @return 新建订单，status=CREATED，金额与明细为服务端快照
     */
    @PostMapping("/api/orders")
    ApiResponse<OrderResponse> create(@RequestBody CreateOrderRequest request);

    /**
     * 查询订单详情。
     *
     * @param orderNo 订单号
     * @return 订单详情（含商品明细快照）；订单不存在返回 404（ORDER_NOT_FOUND 5001）
     */
    @GetMapping("/api/orders/{orderNo}")
    ApiResponse<OrderResponse> detail(@PathVariable("orderNo") String orderNo);

    /**
     * 分页查询当前买家的订单。
     *
     * @param page 页码，从 1 开始，默认 1
     * @param size 每页条数，默认 10，允许范围 1~100
     * @param status 可选状态过滤（CREATED/PAID/CANCELLED），为空表示不过滤
     * @return 按 createdAt 降序、id 降序稳定排序的分页结果
     */
    @GetMapping("/api/orders/page")
    ApiResponse<PageResult<OrderResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "status", required = false) String status);

    /**
     * 取消订单（选修占位，本轮不实现）。
     *
     * <p>技术方案把取消列为选修项，本轮 Controller 不映射此路径，也不提供可用实现；
     * 仅保留契约签名以保持对外路径稳定，调用方不应依赖。</p>
     *
     * @param orderNo 订单号
     */
    @PostMapping("/api/orders/{orderNo}/cancel")
    ApiResponse<Void> cancel(@PathVariable("orderNo") String orderNo);
}
