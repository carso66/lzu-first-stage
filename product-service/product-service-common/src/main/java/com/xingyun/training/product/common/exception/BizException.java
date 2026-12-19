package com.xingyun.training.product.common.exception;

/**
 * <p> @description 商品服务业务异常，只承载统一错误码。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public class BizException extends RuntimeException {
    private final int code;

    public BizException(ProductServiceErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public int getCode() {
        return code;
    }
}
