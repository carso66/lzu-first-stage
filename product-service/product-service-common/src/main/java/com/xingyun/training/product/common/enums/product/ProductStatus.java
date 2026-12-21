package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 商品状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum ProductStatus {
    DRAFT,
    ON,
    OFF;

    /**
     * 按字符串解析商品状态：null/空串返回 null（表示分页不过滤），
     * 忽略大小写匹配枚举名，非法值抛 PARAM_ERROR(400)。
     */
    public static ProductStatus from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (ProductStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
    }
}
