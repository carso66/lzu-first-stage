package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 支付状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum PaymentStatus {
    INIT,
    SUCCESS,
    FAILED;

    /**
     * 根据状态名称字符串解析枚举，未匹配时抛出参数错误。
     */
    public static PaymentStatus from(String code) {
        for (PaymentStatus status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
