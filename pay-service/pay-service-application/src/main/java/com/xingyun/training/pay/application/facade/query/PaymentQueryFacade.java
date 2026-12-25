package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.PaymentResponse;

/**
 * 支付单查询用例，由对外门面传入已解析的买家身份。
 * <p>W3 本轮第 3 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface PaymentQueryFacade {

    /**
     * 通过关联订单核对归属并查询本人支付单。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param paymentNo 支付单号
     * @return 本人支付单详情
     * @throws com.xingyun.training.pay.common.exception.BizException 支付单不存在或归属不匹配时，错误码为 {@code PAYMENT_NOT_FOUND}
     */
    PaymentResponse detail(Long buyerId, String paymentNo);
}
