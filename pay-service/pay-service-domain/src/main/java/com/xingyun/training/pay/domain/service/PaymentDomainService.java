package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;

/**
 * 支付领域规则入口：纯静态、无 Spring、无数据库，可用纯 JUnit 5 测试。
 * 第 4 步只定义签名与规则，方法体在第 9 步实现。
 */
public final class PaymentDomainService {

    private PaymentDomainService() {
    }

    /**
     * 由待支付订单创建 INIT 支付单：paymentNo 用入参，amount=order.amount，
     * orderNo 与 idempotentKey 都取 order.orderNo（§4.6、§7.2）。
     */
    public static Payment createPayment(String paymentNo, Order order) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 支付发起守卫：订单非 CREATED 时先抛 BizException(INVALID_STATUS 5104)（D06 方案1）；
     * 订单 CREATED 且已有非 INIT 支付单时抛 BizException(DUPLICATE_PAY 5103)。
     * existing 为 null（尚无支付单）或 INIT（由编排层复用）时允许。
     */
    public static void assertCanInitiate(Order order, Payment existing) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * mock-success 守卫：INIT 允许；SUCCESS 幂等放行（由编排层短路，不再更新）；
     * FAILED 抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanMockSuccess(Payment payment) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 仅 INIT 可转 FAILED，其他状态抛 BizException(INVALID_STATUS 5104)。
     * 该规则保留给状态机纯单测；D04-A：不新增 HTTP 入口。
     */
    public static void assertCanMarkFailed(Payment payment) {
        throw new UnsupportedOperationException("第 9 步实现");
    }
}
