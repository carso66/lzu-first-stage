package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.domain.request.payment.PaymentDetailRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;

/**
 * 支付读用例定义；通过关联订单校验当前买家归属。
 * 实现时从 UserContext 校验 BUYER、accountId 与业务 userId，并检查资源归属。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public interface PaymentQueryFacade {

    /**
     * 查询本人订单的支付单，支付单不存在或越权时明确拒绝。
     *
     * @param request 支付单定位参数
     * @return 支付金额及当前状态
     */
    PaymentResponse detail(PaymentDetailRequest request);
}
