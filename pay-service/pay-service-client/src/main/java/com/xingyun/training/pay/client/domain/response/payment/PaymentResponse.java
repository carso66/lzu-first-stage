package com.xingyun.training.pay.client.domain.response.payment;

import lombok.Data;

/**
 * 支付结果；复用 INIT 时返回相同 paymentNo。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class PaymentResponse {

    /** 业务支付单号。 */
    private String paymentNo;

    /** 关联的业务订单号。 */
    private String orderNo;

    /** 支付金额，单位分，取自订单。 */
    private Long amount;

    /** 支付状态名称 INIT、SUCCESS 或 FAILED。 */
    private String status;
}
