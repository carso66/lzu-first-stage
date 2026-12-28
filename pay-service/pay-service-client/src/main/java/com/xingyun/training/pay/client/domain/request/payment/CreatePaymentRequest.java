package com.xingyun.training.pay.client.domain.request.payment;

import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.enums.payment.PaymentChannelEnum;
import com.xingyun.training.pay.common.validation.EnumValue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 模拟支付请求；缺省渠道为 MOCK，显式 null、空白或其他值拒绝。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class CreatePaymentRequest {

    /** 待支付业务订单号，归属由服务端校验。 */
    @NotBlank(message = "订单号不能为空")
    @Size(max = PayApiConstants.BUSINESS_NO_MAX_LENGTH, message = "订单号过长")
    private String orderNo;

    /** 模拟渠道，当前仅支持 MOCK。 */
    @NotBlank(message = "支付渠道不能为空")
    @EnumValue(value = PaymentChannelEnum.class, message = "仅支持 MOCK 模拟支付")
    private String channel = PaymentChannelEnum.MOCK.name();
}
