package com.xingyun.training.pay.application.facade;

import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 将支付客户端契约委托给支付写入与查询门面。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class PaymentFacadeImpl implements PaymentFacade {

    private final PaymentCmdFacade paymentCmdFacade;
    private final PaymentQueryFacade paymentQueryFacade;

    /** 发起模拟支付。 */
    @Override
    public ApiResponse<PaymentResponse> create(CreatePaymentRequest request) {
        return ResponseUtil.success(paymentCmdFacade.create(request));
    }

    /** 查询支付单。 */
    @Override
    public ApiResponse<PaymentResponse> detail(String paymentNo) {
        return ResponseUtil.success(paymentQueryFacade.detail(paymentNo));
    }

    /** 处理模拟支付成功回调。 */
    @Override
    public ApiResponse<PaymentResponse> mockSuccess(String paymentNo) {
        return ResponseUtil.success(paymentCmdFacade.mockSuccess(paymentNo));
    }
}
