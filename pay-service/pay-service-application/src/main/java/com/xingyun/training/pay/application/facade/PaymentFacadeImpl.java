package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.common.api.ApiResponse;
import org.springframework.stereotype.Service;

/**
 * 支付 client 门面实现：只把调用委托给支付写/读用例，不承载 HTTP 映射或业务规则。
 *
 * <p>HTTP 入口在 {@code PaymentController}；本类负责实现 client 契约供调用方使用。</p>
 */
@Service
public class PaymentFacadeImpl implements PaymentFacade {

    private final PaymentCmdFacade paymentCmdFacade;
    private final PaymentQueryFacade paymentQueryFacade;

    /** 注入支付写用例和读用例门面。 */
    public PaymentFacadeImpl(PaymentCmdFacade paymentCmdFacade,
                             PaymentQueryFacade paymentQueryFacade) {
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
