package com.xingyun.training.pay.common.enums.order;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * 订单状态定义；只允许 CREATED 到 PAID 或 CANCELLED，终态不可逆。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public enum OrderStatusEnum {

    /** 待支付。 */
    CREATED,
    /** 已支付，终态。 */
    PAID,
    /** 已取消，终态；取消功能为选修。 */
    CANCELLED;

    /**
     * 严格解析对外字符串；缺失、空白、大小写错误或未知值均为参数错误。
     * 可选筛选条件应由调用方在非空时再执行解析。
     *
     * @param value 精确枚举名称
     * @return 对应枚举
     */
    public static OrderStatusEnum from(String value) {
        for (OrderStatusEnum candidate : values()) {
            if (candidate.name().equals(value)) {
                return candidate;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
