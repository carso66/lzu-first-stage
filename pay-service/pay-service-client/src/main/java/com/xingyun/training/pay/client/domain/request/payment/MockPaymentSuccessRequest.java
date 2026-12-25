package com.xingyun.training.pay.client.domain.request.payment;

import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 支付定位请求；模拟成功仍需检查当前买家与订单归属。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class MockPaymentSuccessRequest {

    /** 业务支付单号。 */
    @NotBlank(message = "支付单号不能为空")
    @Size(max = PayApiConstants.BUSINESS_NO_MAX_LENGTH, message = "支付单号过长")
    private String paymentNo;
}
