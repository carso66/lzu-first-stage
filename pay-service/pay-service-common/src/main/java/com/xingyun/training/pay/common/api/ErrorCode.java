package com.xingyun.training.pay.common.api;

/**
 * <p> @description 错误码。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum ErrorCode {
    SUCCESS(0, "成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源冲突"),
    INTERNAL_ERROR(500, "系统异常"),
    /** 用户/商品服务不可达、超时、协议异常等依赖失败（D07-A 已确认新增 503）。 */
    DEPENDENCY_UNAVAILABLE(503, "依赖服务暂不可用"),
    ORDER_NOT_FOUND(5001, "订单不存在"),
    PAYMENT_NOT_FOUND(5101, "支付单不存在"),
    STOCK_NOT_ENOUGH(5102, "库存不足"),
    DUPLICATE_PAY(5103, "重复支付"),
    INVALID_STATUS(5104, "非法状态");

    private final int code;
    private final String message;
    ErrorCode(int code, String message) { this.code = code; this.message = message; }
    public int getCode() { return code; }
    public String getMessage() { return message; }
}
