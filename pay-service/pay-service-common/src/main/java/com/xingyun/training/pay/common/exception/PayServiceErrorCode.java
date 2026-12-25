package com.xingyun.training.pay.common.exception;

import lombok.Getter;

/**
 * 支付服务错误码：保留既有数字契约，业务异常只能通过枚举构造。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Getter
public enum PayServiceErrorCode {

    /** 调用成功。 */
    SUCCESS(0, "成功"),
    /** 参数、枚举输入或金额计算边界非法。 */
    PARAM_ERROR(400, "参数错误"),
    /** 未登录或登录失效。 */
    UNAUTHORIZED(401, "未登录或登录已过期"),
    /** 身份、实时启用状态或资源归属不满足要求。 */
    FORBIDDEN(403, "无权限"),
    /** 通用资源不存在。 */
    NOT_FOUND(404, "资源不存在"),
    /** 通用业务冲突。 */
    CONFLICT(409, "资源冲突"),
    /** 上游故障或内部失败，不能映射成库存不足。 */
    INTERNAL_ERROR(500, "系统异常"),
    /** 订单不存在。 */
    ORDER_NOT_FOUND(5001, "订单不存在"),
    /** 支付单不存在。 */
    PAYMENT_NOT_FOUND(5101, "支付单不存在"),
    /** 库存不足或最终扣减条件不满足。 */
    STOCK_NOT_ENOUGH(5102, "库存不足"),
    /** 已支付或已有不允许重建的支付单。 */
    DUPLICATE_PAY(5103, "重复支付"),
    /** 业务状态不允许当前操作。 */
    INVALID_STATUS(5104, "非法状态");

    /** 对外业务码。 */
    private final int code;

    /** 统一错误文案。 */
    private final String message;

    PayServiceErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
