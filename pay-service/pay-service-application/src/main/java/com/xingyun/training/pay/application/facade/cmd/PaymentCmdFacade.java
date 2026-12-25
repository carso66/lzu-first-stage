package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;

/**
 * 发起支付和模拟成功回调的写用例，由对外门面传入已解析的买家身份。
 * <p>W3 本轮第 3 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface PaymentCmdFacade {

    /**
     * 为本人待支付订单创建或复用 {@code INIT} 支付单，应付金额取自订单总额。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param request 订单号及模拟渠道
     * @return 新建或复用的支付单
     */
    PaymentResponse create(Long buyerId, CreatePaymentRequest request);

    /**
     * 处理本人支付单的模拟成功回调。首次成功时将订单更新为 {@code PAID}。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param paymentNo 支付单号
     * @return {@code SUCCESS} 支付单，重复回调返回已有支付单
     */
    PaymentResponse mockSuccess(Long buyerId, String paymentNo);
}
