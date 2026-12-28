package com.xingyun.training.pay.domain.aggregate.payment.entity;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;

import lombok.Data;

/**
 * <p> @description 支付单信息实体，通过订单号关联订单。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class PaymentInfo {

    /** 业务支付单号 */
    private String paymentNo;
    /** 关联业务订单号 */
    private String orderNo;
    /** 取自订单的支付金额，单位分 */
    private Long amount;
    /** 支付单状态 */
    private PaymentStatusEnum status;
    /** 骨架保留字段，本期不参与唯一性判断 */
    private String idempotentKey;
}
