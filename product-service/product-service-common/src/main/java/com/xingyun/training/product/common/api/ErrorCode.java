package com.xingyun.training.product.common.api;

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
    /** 无法可靠确认远程身份时拒绝操作，不降级为默认有效卖家。 */
    USER_SERVICE_UNAVAILABLE(503, "用户服务暂不可用"),
    CATEGORY_NOT_FOUND(4001, "类目不存在"),
    CATEGORY_NAME_EXISTS(4002, "同级类目重名"),
    CATEGORY_CYCLE(4003, "类目不能成环"),
    ATTRIBUTE_REQUIRED(4004, "必填属性缺失"),
    PRODUCT_NOT_FOUND(4101, "商品不存在"),
    SKU_NOT_FOUND(4201, "SKU 不存在"),
    STOCK_NOT_ENOUGH(4202, "库存不足");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) { this.code = code; this.message = message; }
    public int getCode() { return code; }
    public String getMessage() { return message; }
}
