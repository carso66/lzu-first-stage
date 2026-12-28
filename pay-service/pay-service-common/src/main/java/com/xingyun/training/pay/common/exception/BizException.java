package com.xingyun.training.pay.common.exception;

import lombok.Getter;

/**
 * 业务异常：只接受服务错误码枚举，避免任意数字与文案散落在业务层。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Getter
public class BizException extends RuntimeException {

    /** 可供异常处理器映射的业务码。 */
    private final int code;

    /**
     * 使用统一错误码及其文案创建业务异常。
     *
     * @param errorCode 服务错误码
     */
    public BizException(PayServiceErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }
}
