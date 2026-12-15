package com.xingyun.training.product.common.enums.category;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 通用启停枚举：携带 code 与文案，领域对象只持有 code。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public enum CommonStatusEnum {

    ENABLED(1, "启用"),
    DISABLED(0, "禁用");

    /** 状态码，落库与跨层传递只用它 */
    private final int code;
    /** 文案，仅用于展示与日志 */
    private final String message;

    CommonStatusEnum(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 获取状态码。
     */
    public int getCode() {
        return code;
    }

    /**
     * 获取状态文案。
     */
    public String getMessage() {
        return message;
    }

    /**
     * 从状态码解析；null 表示未传（返回 null），非空非法值统一抛业务异常。
     */
    public static CommonStatusEnum from(Integer code) {
        if (code == null) {
            return null;
        }
        for (CommonStatusEnum status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.STATUS_INVALID);
    }
}
