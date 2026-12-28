package com.xingyun.training.pay.common.exception;

/**
 * <p> @description 支付服务错误码，保留既有业务码与对外语义。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public enum PayServiceErrorCode {
    /** 成功 */
    SUCCESS(0, "成功"),
    /** 参数错误 */
    PARAM_ERROR(400, "参数错误"),
    /** 未登录或登录已过期 */
    UNAUTHORIZED(401, "未登录或登录已过期"),
    /** 无权限 */
    FORBIDDEN(403, "无权限"),
    /** 资源不存在 */
    NOT_FOUND(404, "资源不存在"),
    /** 资源冲突 */
    CONFLICT(409, "资源冲突"),
    /** 系统异常 */
    INTERNAL_ERROR(500, "系统异常"),
    /** 订单不存在 */
    ORDER_NOT_FOUND(5001, "订单不存在"),
    /** 支付单不存在 */
    PAYMENT_NOT_FOUND(5101, "支付单不存在"),
    /** 库存不足 */
    STOCK_NOT_ENOUGH(5102, "库存不足"),
    /** 重复支付 */
    DUPLICATE_PAY(5103, "重复支付"),
    /** 非法状态 */
    INVALID_STATUS(5104, "非法状态");

    /** 业务错误码 */
    private final int code;
    /** 错误提示 */
    private final String message;

    PayServiceErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 获取业务错误码。 */
    public int getCode() {
        return code;
    }

    /** 获取错误提示。 */
    public String getMessage() {
        return message;
    }
}
