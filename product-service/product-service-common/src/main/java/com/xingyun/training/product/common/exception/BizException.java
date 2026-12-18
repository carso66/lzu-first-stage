package com.xingyun.training.product.common.exception;

/**
 * <p> @description 业务异常。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public class BizException extends RuntimeException {

    /** 对外返回的业务错误码。 */
    private final ProductServiceErrorCode errorCode;

    /** 使用统一错误码及其默认提示构造业务异常。 */
    public BizException(ProductServiceErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /** 获取业务错误码。 */
    public int getCode() {
        return errorCode.getCode();
    }

    /** 获取业务异常对应的枚举。 */
    public ProductServiceErrorCode getErrorCode() {
        return errorCode;
    }
}
