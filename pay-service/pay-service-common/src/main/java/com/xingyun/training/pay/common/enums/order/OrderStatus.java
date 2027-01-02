package com.xingyun.training.pay.common.enums.order;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 订单状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum OrderStatus {
    CREATED,
    PAID,
    CANCELLED;

    /**
     * 根据状态名称字符串解析枚举，未匹配时抛出参数错误。
     */
    public static OrderStatus from(String code) {
        for (OrderStatus status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
