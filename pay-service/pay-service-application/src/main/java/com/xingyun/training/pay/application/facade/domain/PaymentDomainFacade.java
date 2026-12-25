package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.domain.model.payment.Payment;

import java.util.Optional;

/**
 * 支付领域门面，供 Cmd 和 Query 操作支付聚合。
 * <p>W3 本轮第 4 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface PaymentDomainFacade {

    /**
     * 按支付单号读取支付单。
     *
     * @param paymentNo 支付单号
     * @return 查到的支付单
     * @throws com.xingyun.training.pay.common.exception.BizException 支付单不存在时，错误码为 {@code PAYMENT_NOT_FOUND}
     */
    Payment getByPaymentNo(String paymentNo);

    /**
     * 发起支付时按订单号查询已有支付单。
     *
     * @param orderNo 订单号
     * @return 已有支付单，尚未创建时返回 {@code Optional.empty()}
     */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 保存新支付单。
     *
     * @param payment 待保存的支付单
     * @return 已保存的支付单
     */
    Payment save(Payment payment);

    /**
     * 仅将 {@code INIT} 支付单更新为 {@code SUCCESS}。
     *
     * @param paymentNo 支付单号
     * @return {@code 1} 表示更新成功，{@code 0} 表示条件未命中
     */
    int markSuccessIfInit(String paymentNo);
}
