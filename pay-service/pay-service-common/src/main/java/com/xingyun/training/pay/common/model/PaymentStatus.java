package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;

/**
 * <p> @description 支付状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum PaymentStatus {
    /** 已初始化 */
    INIT,
    /** 支付成功 */
    SUCCESS,
    /** 支付失败 */
    FAILED;

    // W3 本轮第 1 步新增。按原有枚举名解析支付状态，非法名称抛出参数错误。
    public static PaymentStatus from(String value) {
        for (PaymentStatus status : values()) {
            if (status.name().equals(value)) {
                return status;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR);
    }
}
