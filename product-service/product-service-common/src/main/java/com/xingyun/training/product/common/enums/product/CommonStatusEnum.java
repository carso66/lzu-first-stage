package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 通用启停枚举。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public enum CommonStatusEnum {

    /** 启用。 */
    ENABLED(1),
    /** 禁用。 */
    DISABLED(0);

    /** 状态码。 */
    private final int code;

    CommonStatusEnum(int code) {
        this.code = code;
    }

    /** 获取状态码。 */
    public int getCode() {
        return code;
    }

    /** 解析启停状态码，空值和未知状态码均为参数错误。 */
    public static CommonStatusEnum from(Integer code) {
        if (code != null) {
            for (CommonStatusEnum status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
        }
        throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
    }
}
