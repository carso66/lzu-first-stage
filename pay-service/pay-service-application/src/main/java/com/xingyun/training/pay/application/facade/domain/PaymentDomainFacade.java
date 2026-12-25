package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import java.util.Optional;

/**
 * 支付聚合操作定义；跨订单聚合的校验和事务由 PaymentCmd 编排。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface PaymentDomainFacade {

    /**
     * 新增支付单并回填主键；order_no 唯一索引兜底并发。
     * @param payment 金额取自订单的 INIT 支付单
     * @return 保存后的支付单
     */
    Payment create(Payment payment);

    /**
     * 按支付号读取；不存在时抛 PAYMENT_NOT_FOUND。
     * @param paymentNo 业务支付单号
     * @return 支付单
     */
    Payment getByPaymentNo(String paymentNo);

    /**
     * 查找订单已有的支付单，尚未创建是正常结果。
     * @param orderNo 业务订单号
     * @return 已有支付单或 Optional.empty()
     */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 先持有订单锁，再按订单号当前读并锁定支付单，避免快照读漏掉并发创建。
     * @param orderNo 已锁定的业务订单号
     * @return 当前支付单或 Optional.empty()
     */
    Optional<Payment> findByOrderNoForUpdate(String orderNo);

    /**
     * 先持有对应订单锁，再按支付号当前读；不存在时抛 PAYMENT_NOT_FOUND。
     * @param paymentNo 业务支付单号
     * @return 当前支付单
     */
    Payment getByPaymentNoForUpdate(String paymentNo);

    /**
     * 按预期状态更新；与订单状态更新处于同一个 Cmd 本地事务。
     * @param paymentNo 业务支付单号
     * @param expectedStatus 允许更新的原状态
     * @param targetStatus 已校验的目标状态
     * @return 是否恰好更新一行；false 不能无条件当作幂等成功
     */
    boolean updateStatus(String paymentNo, PaymentStatusEnum expectedStatus, PaymentStatusEnum targetStatus);
}
