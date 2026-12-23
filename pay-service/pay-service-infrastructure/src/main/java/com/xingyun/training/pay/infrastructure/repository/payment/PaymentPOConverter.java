package com.xingyun.training.pay.infrastructure.repository.payment;

import com.xingyun.training.pay.domain.model.payment.Payment;

/**
 * 支付单持久化对象与领域对象之间的转换器（第 5 步仅定义接口）。
 *
 * <p>本步只声明方法签名：暂不加 {@code @Mapper}、不声明 {@code INSTANCE}、不生成实现；
 * 第 7 步再使用 MapStruct 提供实现。PaymentStatus 枚举名与 id/时间/版本字段的映射由实现负责。
 */
public interface PaymentPOConverter {
    /** 支付单领域对象 → payment 行对象。 */
    PaymentPO toPO(Payment payment);

    /** payment 行对象 → 支付单领域对象。 */
    Payment toDomain(PaymentPO paymentPO);
}
