package com.xingyun.training.pay.application.domain.response.payment;

import lombok.Data;

/**
 * <p> @description 支付响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class PaymentResponseVO {
    private String paymentNo;
    private String orderNo;
    private Long amount;
    private String status;
}
