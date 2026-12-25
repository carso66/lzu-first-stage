package com.xingyun.training.pay.client.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发起支付请求。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CreatePaymentRequest {
    /** 订单号，必填；按订单创建（或复用）唯一支付单。 */
    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    /**
     * 支付渠道标识，选填。本轮仅接受该字段，不落库、不按渠道分支（Payment 表无 channel 列）；
     * 传与不传、传任意值都不会改变支付行为。
     */
    private String channel;
}
