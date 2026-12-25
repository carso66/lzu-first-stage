package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 支付对外契约（供本服务 Controller 与外部 Feign 调用方共用）。
 *
 * <p>所有接口均需登录态（Bearer Token），并校验所涉订单（或支付单所属订单）的买家归属：
 * 非本人访问返回 403（FORBIDDEN）。统一响应 {@link ApiResponse}：成功 code=0、HTTP 200。</p>
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "pay-service", contextId = "paymentFacade")
public interface PaymentFacade {

    /**
     * 发起支付。
     *
     * <p>一个订单只有一个支付单：若已存在 INIT 支付单则直接复用并返回同一 paymentNo。
     * 订单不存在返回 404（ORDER_NOT_FOUND 5001）；订单非 CREATED 返回 409
     * （INVALID_STATUS 5104）；订单 CREATED 但已有 SUCCESS/FAILED 支付单返回 409
     * （DUPLICATE_PAY 5103）。channel 为兼容字段：接受但不落库、不按渠道分支。</p>
     *
     * @param request 支付请求，orderNo 必填
     * @return 新建或复用的支付单，status=INIT
     */
    @PostMapping("/api/payments")
    ApiResponse<PaymentResponse> create(@RequestBody CreatePaymentRequest request);

    /**
     * 查询支付单详情。
     *
     * @param paymentNo 支付单号
     * @return 支付单详情；不存在返回 404（PAYMENT_NOT_FOUND 5101）
     */
    @GetMapping("/api/payments/{paymentNo}")
    ApiResponse<PaymentResponse> detail(@PathVariable("paymentNo") String paymentNo);

    /**
     * mock 支付成功（演示用）。
     *
     * <p>在同一事务内把 INIT 支付单置为 SUCCESS、把所属订单置为 PAID。
     * 支付单已是 SUCCESS 时幂等返回 200（不再写库，即使所属订单已是 PAID）；
     * 支付单 FAILED 时返回 409（INVALID_STATUS 5104）；支付单为 INIT 且所属订单
     * 非 CREATED 时返回 409（INVALID_STATUS 5104），失败时支付单状态不变。</p>
     *
     * @param paymentNo 支付单号
     * @return 支付成功后的支付单，status=SUCCESS
     */
    @PostMapping("/api/payments/{paymentNo}/mock-success")
    ApiResponse<PaymentResponse> mockSuccess(@PathVariable("paymentNo") String paymentNo);
}
