package com.xingyun.training.pay.domain.aggregate.payment.repository;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

import java.util.Optional;

/**
 * 支付聚合仓储契约；仅定义数据库能力，唯一冲突和事务由上层处理。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface PaymentRepository {

    /**
     * 按支付单号普通读取。
     * @param paymentNo 业务支付单号
     * @return 支付单或 Optional.empty()
     */
    Optional<Payment> findByPaymentNo(String paymentNo);

    /**
     * 按订单号普通读取；没有支付单是正常结果。
     * @param orderNo 业务订单号
     * @return 支付单或 Optional.empty()
     */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 必须先持有对应 orders 行锁，再按订单号锁定并当前读取支付单。
     * 不得用已建立快照的普通读替代，避免并发创建后仍误判不存在。
     * @param orderNo 已锁定的业务订单号
     * @return 当前支付单或 Optional.empty()
     */
    Optional<Payment> findByOrderNoForUpdate(String orderNo);

    /**
     * 先锁订单，再锁定并当前读取支付单；调用方必须保持本地事务。
     * @param paymentNo 业务支付单号
     * @return 当前支付单或 Optional.empty()
     */
    Optional<Payment> findByPaymentNoForUpdate(String paymentNo);

    /**
     * 只新增并回填主键，order_no 与 payment_no 唯一索引兜底。
     * 若发生唯一冲突，上层先退出失败事务，再重查或返回409。
     * @param payment INIT 支付聚合
     * @return 保存后的支付单
     */
    Payment save(Payment payment);

    /**
     * 按支付号及预期状态原子更新，只修改状态和更新时间。
     * @param paymentNo 业务支付单号
     * @param expectedStatus 预期原状态
     * @param targetStatus 已校验的目标状态
     * @return 是否恰好影响一行，false 不能直接认定为幂等成功
     */
    boolean updateStatus(String paymentNo, PaymentStatusEnum expectedStatus, PaymentStatusEnum targetStatus);
}
