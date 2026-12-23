package com.xingyun.training.pay.domain.model.payment;

import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 支付单聚合根。
 *
 * 不变量：paymentNo 非空且唯一；orderNo 唯一（一订单一支付单）；
 * amount = 对应订单的 amount；状态只按支付状态机流转。
 * 支付单通过 orderNo 引用订单，不持有 Order 对象。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Payment extends BaseEntity {
    /** 支付单号，格式 PAY + 32 位无横线 UUID。 */
    private String paymentNo;
    /** 关联订单编号（一订单一支付单，库表 uk_payment_order 唯一约束兜底）。 */
    private String orderNo;
    /** 支付金额（分）= 订单 amount。 */
    private Long amount;
    /** 支付状态：新建时为 INIT。 */
    private PaymentStatus status;
    /** 幂等键，本轮存 orderNo（§4.6）。 */
    private String idempotentKey;
}
