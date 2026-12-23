package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;

/**
 * <p> @description 编排当前登录买家的支付写操作。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentCmdFacade {

    /** 为当前账号的待支付订单发起模拟支付，已有初始化支付单时复用。 */
    PaymentResponse create(CreatePaymentRequest request);

    /** 模拟当前账号的支付单成功并更新关联订单，已成功时直接返回原结果。 */
    PaymentResponse mockSuccess(String paymentNo);
}
