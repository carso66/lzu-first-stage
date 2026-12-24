package com.xingyun.training.pay.application.domain.request.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发起支付的 HTTP 请求 VO。
 */
@Data
@Schema(description = "发起支付请求")
public class CreatePaymentRequestVO {

    /** 订单号，必填；按订单新建或复用唯一支付单。 */
    @NotBlank(message = "订单号不能为空")
    @Schema(description = "订单号", example = "ORD0123456789abcdef0123456789abcdef")
    private String orderNo;

    /** 兼容字段：接受任意字符串，但不落库、不影响支付行为。 */
    @Schema(description = "支付渠道标识，选填；本轮仅接收，不落库、不按渠道分支", example = "MOCK")
    private String channel;
}
