package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p> @description 支付对外 HTTP 与 Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@FeignClient(name = "pay-service", contextId = "paymentFacade")
public interface PaymentFacade {

    /** 发起模拟支付。同一待支付订单已存在初始化支付单时复用该支付单。 */
    @PostMapping(PayApiConstants.PAYMENT_CREATE)
    ApiResponse<PaymentResponse> create(@RequestBody CreatePaymentRequest request);

    /** 查询当前账号的支付单及状态。 */
    @GetMapping(PayApiConstants.PAYMENT_DETAIL)
    ApiResponse<PaymentResponse> detail(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo);

    /** 模拟支付成功。已成功的支付单重复调用时返回原结果。 */
    @PostMapping(PayApiConstants.PAYMENT_MOCK_SUCCESS)
    ApiResponse<PaymentResponse> mockSuccess(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo);
}
