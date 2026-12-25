package com.xingyun.training.pay.application.domain.response.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 支付单详情 / 支付操作结果的 HTTP 响应 VO。
 */
@Data
@Schema(description = "支付单详情")
public class PaymentResponseVO {

    /** 支付单号，全局唯一。 */
    @Schema(description = "支付单号，全局唯一")
    private String paymentNo;

    /** 所属订单号（一个订单只有一个支付单）。 */
    @Schema(description = "所属订单号")
    private String orderNo;

    /** 支付金额，等于订单总额，单位：分。 */
    @Schema(description = "支付金额，等于订单总额，单位：分")
    private Long amount;

    /** 支付状态：INIT、SUCCESS 或 FAILED。 */
    @Schema(description = "支付状态", allowableValues = {"INIT", "SUCCESS", "FAILED"})
    private String status;
}
