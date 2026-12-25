package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 支付渠道。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public enum PaymentChannelEnum {
    /** 模拟支付 */
    MOCK(PaymentChannelEnum.MOCK_CODE);

    /** 模拟支付的对外渠道编码，可用于请求参数校验 */
    public static final String MOCK_CODE = "MOCK";

    /** 与对外契约一致的字符串编码 */
    private final String code;

    PaymentChannelEnum(String code) {
        this.code = code;
    }

    /** 获取字符串编码。 */
    public String getCode() {
        return code;
    }

    /** 按精确编码解析，空值和未知值均视为参数错误。 */
    public static PaymentChannelEnum from(String code) {
        for (PaymentChannelEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
