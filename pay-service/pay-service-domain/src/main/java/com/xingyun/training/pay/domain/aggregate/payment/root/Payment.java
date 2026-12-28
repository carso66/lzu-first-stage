package com.xingyun.training.pay.domain.aggregate.payment.root;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 支付聚合根：通过订单号关联订单，金额取自订单总额。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class Payment extends BaseEntity {

    /** 唯一业务支付单号。 */
    private String paymentNo;

    /** 关联的业务订单号，同一订单最多一张支付单。 */
    private String orderNo;

    /** 支付金额，单位分，禁止从客户端接收。 */
    private Long amount;

    /** 支付状态，新支付单由应用流程设置为 INIT。 */
    private PaymentStatusEnum status;

    /** 保留的内部幂等追踪字段，不能替代订单号唯一索引。 */
    private String idempotentKey;
}
