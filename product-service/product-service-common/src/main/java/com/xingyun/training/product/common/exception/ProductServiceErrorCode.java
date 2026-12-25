package com.xingyun.training.product.common.exception;

/**
 * <p> @description 商品域错误码枚举：所有业务异常必须使用这里的枚举，禁止在业务代码里散落错误文案。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum ProductServiceErrorCode {
    SUCCESS(0, "成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源冲突"),
    INTERNAL_ERROR(500, "系统异常"),
    CATEGORY_NOT_FOUND(4001, "类目不存在"),
    CATEGORY_NAME_EXISTS(4002, "同级类目重名"),
    CATEGORY_CYCLE(4003, "类目不能成环"),
    ATTRIBUTE_REQUIRED(4004, "必填属性缺失"),
    PRODUCT_NOT_FOUND(4101, "商品不存在"),
    SKU_NOT_FOUND(4201, "SKU 不存在"),
    STOCK_NOT_ENOUGH(4202, "库存不足"),
    DEDUCT_RECORD_NOT_FOUND(4203, "扣减记录不存在");

    /** 业务码 */
    private final int code;
    /** 错误文案 */
    private final String message;

    ProductServiceErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 获取业务错误码。
     */
    public int getCode() {
        return code;
    }

    /**
     * 获取错误提示文案。
     */
    public String getMessage() {
        return message;
    }
}