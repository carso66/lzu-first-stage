package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;

/**
 * <p> @description 订单状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum OrderStatus {
    /** 待支付 */
    CREATED,
    /** 已支付 */
    PAID,
    /** 已取消 */
    CANCELLED;

    // W3 本轮第 1 步新增。按原有枚举名解析订单状态，非法名称抛出参数错误。
    public static OrderStatus from(String value) {
        for (OrderStatus status : values()) {
            if (status.name().equals(value)) {
                return status;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR);
    }
}
