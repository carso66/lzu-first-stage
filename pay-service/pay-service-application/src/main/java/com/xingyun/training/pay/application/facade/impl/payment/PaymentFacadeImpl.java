package com.xingyun.training.pay.application.facade.impl.payment;

import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 支付 Facade 实现：只做编排，HTTP 入口在 PaymentController。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class PaymentFacadeImpl implements PaymentFacade {

    private final PaymentCmdFacade paymentCmdFacade;
    private final PaymentQueryFacade paymentQueryFacade;

    public PaymentFacadeImpl(PaymentCmdFacade paymentCmdFacade, PaymentQueryFacade paymentQueryFacade) {
        this.paymentCmdFacade = paymentCmdFacade;
        this.paymentQueryFacade = paymentQueryFacade;
    }

    @Override
    public ApiResponse<PaymentResponse> create(CreatePaymentRequest request) {
        return ApiResponse.success(paymentCmdFacade.create(request));
    }

    @Override
    public ApiResponse<PaymentResponse> detail(String paymentNo) {
        return ApiResponse.success(paymentQueryFacade.detail(paymentNo));
    }

    @Override
    public ApiResponse<PaymentResponse> mockSuccess(String paymentNo) {
        return ApiResponse.success(paymentCmdFacade.mockSuccess(paymentNo));
    }
}
