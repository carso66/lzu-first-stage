package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;

/**
 * <p> @description 支付状态枚举。
 *
 * 状态机：INIT（待支付）→ SUCCESS（支付成功）/ FAILED（支付失败，D04-A 不提供 HTTP 入口）。
 * SUCCESS 与 FAILED 为终态，不可再流转。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum PaymentStatus {
    INIT,
    SUCCESS,
    FAILED;

    /**
     * 按枚举名精确解析支付状态（大小写敏感）。
     * null、空串、未知值都视为非法输入，统一抛 BizException(PARAM_ERROR)。
     */
    public static PaymentStatus from(String value) {
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "支付状态不能为空");
        }
        try {
            return PaymentStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的支付状态: " + value);
        }
    }
}
