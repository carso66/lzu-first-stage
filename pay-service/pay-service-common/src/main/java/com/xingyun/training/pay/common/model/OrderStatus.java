package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;

/**
 * <p> @description 订单状态枚举。
 *
 * 状态机：CREATED（待支付）→ PAID（已支付）/ CANCELLED（已取消，选修本轮不实现）。
 * 状态只能按状态机流转；守卫规则在第 4 步定义、第 9 步实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum OrderStatus {
    CREATED,
    PAID,
    CANCELLED;

    /**
     * 按枚举名精确解析订单状态（大小写敏感），用于 status 查询参数等外部输入。
     * null、空串、未知值都视为非法输入，统一抛 BizException(PARAM_ERROR)。
     */
    public static OrderStatus from(String value) {
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "订单状态不能为空");
        }
        try {
            return OrderStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的订单状态: " + value);
        }
    }
}
