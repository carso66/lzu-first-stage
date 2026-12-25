package com.xingyun.training.pay.client.response;

import lombok.Data;

/**
 * 支付单详情 / 支付操作结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class PaymentResponse {
    /** 支付单号，全局唯一。 */
    private String paymentNo;

    /** 所属订单号（一个订单只有一个支付单）。 */
    private String orderNo;

    /** 支付金额，等于订单总额，单位：分。 */
    private Long amount;

    /** 支付状态：INIT（待支付）、SUCCESS（支付成功）、FAILED（支付失败，终态）。 */
    private String status;
}
