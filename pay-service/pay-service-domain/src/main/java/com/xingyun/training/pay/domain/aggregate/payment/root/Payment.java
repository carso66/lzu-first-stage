package com.xingyun.training.pay.domain.aggregate.payment.root;

import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import com.xingyun.training.pay.domain.aggregate.payment.entity.PaymentInfo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 支付单聚合根，组合支付信息实体。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Payment extends BaseEntity {

    /** 支付单信息实体 */
    private PaymentInfo paymentInfo = new PaymentInfo();
}
