package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.PaymentResponse;

/**
 * <p> @description 支付单查询门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface PaymentQueryFacade {

    PaymentResponse detail(String paymentNo);
}
