package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p> @description 支付对外 Facade：发起支付/查询/mock 成功。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "pay-service", contextId = "paymentFacade")
public interface PaymentFacade {

    @PostMapping("/api/payments")
    ApiResponse<PaymentResponse> create(@RequestBody CreatePaymentRequest request);

    @GetMapping("/api/payments/{paymentNo}")
    ApiResponse<PaymentResponse> detail(@PathVariable("paymentNo") String paymentNo);

    @PostMapping("/api/payments/{paymentNo}/mock-success")
    ApiResponse<PaymentResponse> mockSuccess(@PathVariable("paymentNo") String paymentNo);
}
