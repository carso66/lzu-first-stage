package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description Facade 实现，暴露 HTTP/Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@RestController
public class PaymentFacadeImpl implements PaymentFacade {

    private static final String TODO = "TODO: W3 实现支付域";

    /** 接收发起模拟支付的请求。 */
    @Override
    public ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        throw new UnsupportedOperationException(TODO + " - 发起支付");
    }

    /** 接收按支付单号查询的请求。 */
    @Override
    public ApiResponse<PaymentResponse> detail(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - 支付查询");
    }

    /** 接收模拟支付成功的请求。 */
    @Override
    public ApiResponse<PaymentResponse> mockSuccess(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - mock 支付成功");
    }
}
