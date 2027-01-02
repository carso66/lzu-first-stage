package com.xingyun.training.pay.application.domain.request.payment;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 创建支付请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CreatePaymentRequestVO {
    @NotBlank(message = "订单号不能为空")
    private String orderNo;
    private String channel;
}
