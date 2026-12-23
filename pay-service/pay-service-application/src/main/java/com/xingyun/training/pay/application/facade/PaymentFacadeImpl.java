package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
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
    public ApiResponse<PaymentResponse> detail(@PathVariable("paymentNo") String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - 支付查询");
    }

    @Override
    public ApiResponse<PaymentResponse> mockSuccess(@PathVariable("paymentNo") String paymentNo) {
        throw new UnsupportedOperationException(TODO + " - mock 支付成功");
    }
}
