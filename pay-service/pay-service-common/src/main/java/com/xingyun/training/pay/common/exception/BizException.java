package com.xingyun.training.pay.common.exception;

/**
 * <p> @description 支付业务异常，仅允许使用服务错误码构造。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public class BizException extends RuntimeException {

    /** 业务错误码 */
    private final int code;

    /** 使用既有业务错误码构造异常。 */
    public BizException(PayServiceErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /** 获取业务错误码。 */
    public int getCode() {
        return code;
    }
}
