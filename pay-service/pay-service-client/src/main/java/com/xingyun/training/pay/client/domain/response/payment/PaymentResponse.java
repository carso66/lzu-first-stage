package com.xingyun.training.pay.client.domain.response.payment;

import lombok.Data;

/**
 * <p> @description 发起支付、查询与模拟成功共用的支付响应。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class PaymentResponse {
    /** 支付单号 */
    private String paymentNo;
    /** 关联订单号 */
    private String orderNo;
    /** 支付金额，单位为分 */
    private Long amount;
    /** 支付单状态编码 */
    private String status;
}
