package com.xingyun.training.pay.common.domain.dto.payment;

import lombok.Data;

/**
 * <p> @description 支付单公共数据。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class PaymentDTO {

    /** 业务支付单号 */
    private String paymentNo;
    /** 关联订单号 */
    private String orderNo;
    /** 支付金额，单位分 */
    private Long amount;
    /** 支付状态编码 */
    private String status;
}
