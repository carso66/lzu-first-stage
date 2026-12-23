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
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@RestController
public class PaymentFacadeImpl implements PaymentFacade {

    private static final String TODO = "TODO: W3 实现支付域";

    @Override
    public ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        throw new UnsupportedOperationException(TODO + " - 发起支付");
    }

    @Override
    public ApiResponse<PaymentResponse> detail(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - 支付查询");
    }

    @Override
    public ApiResponse<PaymentResponse> mockSuccess(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - mock 支付成功");
    }
}
