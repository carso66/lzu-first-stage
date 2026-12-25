package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;

/**
 * 支付领域规则入口：纯静态、无 Spring、无数据库，可用纯 JUnit 5 测试。
 * 状态流转守卫均不修改聚合，是否写库由应用层按守卫结果决定。
 */
public final class PaymentDomainService {

    private PaymentDomainService() {
    }

    /**
     * 由待支付订单创建 INIT 支付单：paymentNo 用入参，amount=order.amount，
     * orderNo 与 idempotentKey 都取 order.orderNo（§4.6、§7.2）。
     */
    public static Payment createPayment(String paymentNo, Order order) {
        // 只允许待支付（CREATED）订单生成支付单；非法状态优先按 INVALID_STATUS 拒绝。
        OrderDomainService.assertCanPay(order);

        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(order.getOrderNo());
        payment.setAmount(order.getAmount());
        payment.setStatus(PaymentStatus.INIT);
        payment.setIdempotentKey(order.getOrderNo());
        return payment;
    }

    /**
     * 支付发起守卫：订单非 CREATED 时先抛 BizException(INVALID_STATUS 5104)（D06 方案1）；
     * 订单 CREATED 且已有非 INIT 支付单时抛 BizException(DUPLICATE_PAY 5103)。
     * existing 为 null（尚无支付单）或 INIT（由编排层复用）时允许。
     */
    public static void assertCanInitiate(Order order, Payment existing) {
        // 判定顺序固定：先看订单状态，再判断是否已有非 INIT 的支付单。
        OrderDomainService.assertCanPay(order);
        if (existing != null && existing.getStatus() != PaymentStatus.INIT) {
            throw new BizException(ErrorCode.DUPLICATE_PAY, "该订单已存在非待支付的支付单");
        }
    }

    /**
     * mock-success 守卫：INIT 允许；SUCCESS 幂等放行（由编排层短路，不再更新）；
     * FAILED 抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanMockSuccess(Payment payment) {
        PaymentStatus status = payment == null ? null : payment.getStatus();
        // SUCCESS 放行只为让编排层识别“已成功”的幂等返回；真正的更新仍必须用 INIT 条件更新。
        if (status != PaymentStatus.INIT && status != PaymentStatus.SUCCESS) {
            throw new BizException(ErrorCode.INVALID_STATUS, "当前支付单状态不允许模拟成功");
        }
    }

    /**
     * 仅 INIT 可转 FAILED，其他状态抛 BizException(INVALID_STATUS 5104)。
     * 该规则保留给状态机纯单测；D04-A：不新增 HTTP 入口。
     */
    public static void assertCanMarkFailed(Payment payment) {
        if (payment == null || payment.getStatus() != PaymentStatus.INIT) {
            throw new BizException(ErrorCode.INVALID_STATUS, "当前支付单状态不允许标记为失败");
        }
    }
}
