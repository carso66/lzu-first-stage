package com.xingyun.training.pay.client.domain.request.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 为待支付订单发起模拟支付的请求。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class CreatePaymentRequest {
    /** 待支付订单号 */
    @NotBlank(message = "订单号不能为空")
    private String orderNo;
    /** 支付渠道，本期仅支持 MOCK */
    @NotBlank(message = "支付渠道不能为空")
    @Pattern(regexp = "MOCK", message = "仅支持 MOCK 支付渠道")
    private String channel;
}
