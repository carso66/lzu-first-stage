package com.xingyun.training.product.common.exception;

/**
 * <p> @description 业务异常。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public class BizException extends RuntimeException {
    private final int code;

    public BizException(ProductServiceErrorCode errorCode) { super(errorCode.getMessage()); this.code = errorCode.getCode(); }
    public BizException(ProductServiceErrorCode errorCode, String message) { super(message); this.code = errorCode.getCode(); }
    public BizException(int code, String message) { super(message); this.code = code; }
    public int getCode() { return code; }
}