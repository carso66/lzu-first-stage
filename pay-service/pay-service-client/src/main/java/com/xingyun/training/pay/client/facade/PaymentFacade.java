package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import jakarta.validation.Valid;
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
@FeignClient(name = PayApiConstants.SERVICE_NAME, contextId = "paymentFacade")
public interface PaymentFacade {

    /** 为本人待支付订单创建或复用 INIT 支付单；渠道缺省为 MOCK。 */
    @PostMapping(PayApiConstants.PAYMENTS)
    ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request);

    /** 查询本人订单的支付单。 */
    @GetMapping(PayApiConstants.PAYMENT_DETAIL)
    ApiResponse<PaymentResponse> detail(@PathVariable("paymentNo") String paymentNo);

    /** 模拟成功回调；重复成功幂等，非法状态拒绝。 */
    @PostMapping(PayApiConstants.PAYMENT_MOCK_SUCCESS)
    ApiResponse<PaymentResponse> mockSuccess(@PathVariable("paymentNo") String paymentNo);
}
