package com.xingyun.training.product.common.model;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 通用启停枚举，仅接受 0/1。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public enum CommonStatus {
    ENABLED(1),
    DISABLED(0);

    private final int code;

    CommonStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static CommonStatus from(Integer code) {
        if (code == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        for (CommonStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
    }
}
