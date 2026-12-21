package com.xingyun.training.product.common.model;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 商品状态枚举，仅接受 DRAFT / ON / OFF。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public enum ProductStatus {
    DRAFT,
    ON,
    OFF;

    /** 严格解析商品状态字符串，非法值统一抛参数错误。 */
    public static ProductStatus from(String value) {
        if (value == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        for (ProductStatus status : values()) {
            if (status.name().equals(value)) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
    }
}
