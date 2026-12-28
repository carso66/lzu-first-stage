package com.xingyun.training.pay.common.enums.order;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 订单状态。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public enum OrderStatusEnum {
    /** 待支付 */
    CREATED("CREATED"),
    /** 已支付 */
    PAID("PAID"),
    /** 已取消 */
    CANCELLED("CANCELLED");

    /** 与对外契约一致的字符串编码 */
    private final String code;

    OrderStatusEnum(String code) {
        this.code = code;
    }

    /** 获取字符串编码。 */
    public String getCode() {
        return code;
    }

    /** 按精确编码解析，空值和未知值均视为参数错误。 */
    public static OrderStatusEnum from(String code) {
        for (OrderStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
