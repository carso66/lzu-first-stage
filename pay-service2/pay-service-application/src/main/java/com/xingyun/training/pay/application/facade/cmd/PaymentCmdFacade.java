package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;

/**
 * <p> @description 编排发起支付与模拟渠道成功回调。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentCmdFacade {

    /** 为当前账号的待支付订单发起模拟支付，已有初始化支付单时复用。 */
    PaymentResponse create(CreatePaymentRequest request);

    /** 按支付单号锁定关联订单并重读支付单，已成功时返回原结果，否则联动更新两者状态。 */
    PaymentResponse mockSuccess(String paymentNo);
}
