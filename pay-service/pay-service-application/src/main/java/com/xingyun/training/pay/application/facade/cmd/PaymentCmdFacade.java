package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;

/**
 * <p> @description 支付单命令门面：创建支付单与模拟支付成功。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface PaymentCmdFacade {

    PaymentResponse create(CreatePaymentRequest request);

    PaymentResponse mockSuccess(String paymentNo);
}
