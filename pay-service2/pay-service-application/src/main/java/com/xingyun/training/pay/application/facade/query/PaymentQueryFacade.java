package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;

/**
 * <p> @description 查询当前登录买家的支付单。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentQueryFacade {

    /** 按支付单号查询支付详情，通过关联订单核验当前账号的归属。 */
    PaymentResponse detail(String paymentNo);
}
