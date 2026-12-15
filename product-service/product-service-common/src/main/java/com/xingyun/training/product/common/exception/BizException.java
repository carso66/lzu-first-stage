package com.xingyun.training.product.common.exception;

/**
 * <p> @description 业务异常：只允许用错误码枚举构造，禁止在业务层手写错误文案。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public class BizException extends RuntimeException {

    /** 业务错误码 */
    private final int code;

    public BizException(ProductServiceErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BizException(ProductServiceErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * 获取业务错误码。
     */
    public int getCode() {
        return code;
    }
}
