package com.xingyun.training.pay.common.exception;

/**
 * <p> @description 业务异常。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public class BizException extends RuntimeException {
    private final int code;
    public BizException(PayServiceErrorCode errorCode) { super(errorCode.getMessage()); this.code = errorCode.getCode(); }
    public BizException(PayServiceErrorCode errorCode, String message) { super(message); this.code = errorCode.getCode(); }
    public BizException(int code, String message) { super(message); this.code = code; }
    public int getCode() { return code; }
}
