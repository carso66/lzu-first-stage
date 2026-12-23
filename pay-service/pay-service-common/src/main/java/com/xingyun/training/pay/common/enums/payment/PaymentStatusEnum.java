package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 支付单状态。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public enum PaymentStatusEnum {
    /** 初始化 */
    INIT("INIT"),
    /** 支付成功 */
    SUCCESS("SUCCESS"),
    /** 支付失败 */
    FAILED("FAILED");

    /** 与对外契约一致的字符串编码 */
    private final String code;

    PaymentStatusEnum(String code) {
        this.code = code;
    }

    /** 获取字符串编码。 */
    public String getCode() {
        return code;
    }

    /** 按精确编码解析，空值和未知值均视为参数错误。 */
    public static PaymentStatusEnum from(String code) {
        for (PaymentStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
