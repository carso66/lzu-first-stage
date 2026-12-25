package com.xingyun.training.pay.domain.model.payment;

import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 支付单聚合根。
 * <p> W3 本轮第 1 步补充原有字段的说明，明确支付金额取自订单总额。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Payment extends BaseEntity {
    /** 支付单号 */
    private String paymentNo;
    /** 关联订单的订单号 */
    private String orderNo;
    /** 应付金额（分），取关联订单的总额 */
    private Long amount;
    /** 支付状态 */
    private PaymentStatus status;
    /** 预留的幂等键 */
    private String idempotentKey;
}
