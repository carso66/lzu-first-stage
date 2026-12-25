package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.request.payment.MockPaymentSuccessRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;

/**
 * 支付写用例定义；跨订单和支付聚合的事务由本层负责，禁止 Cmd 同层互调。
 * 实现时从 UserContext 校验 BUYER、accountId 与业务 userId，并检查资源归属。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public interface PaymentCmdFacade {

    /**
     * 为本人待支付订单创建支付单；已有 INIT 复用，唯一索引兜底并发。
     *
     * @param request 订单号及模拟渠道
     * @return 新建或复用的 INIT 支付单
     */
    PaymentResponse create(CreatePaymentRequest request);

    /**
     * 同事务更新 INIT 到 SUCCESS、CREATED 到 PAID；重复成功幂等返回。
     * FAILED 直接变 SUCCESS 及不一致状态组合必须拒绝。
     *
     * @param request 支付单定位参数
     * @return 成功支付单
     */
    PaymentResponse mockSuccess(MockPaymentSuccessRequest request);
}
