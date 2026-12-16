package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 商品状态枚举。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public enum ProductStatusEnum {
    /** 草稿。 */
    DRAFT,
    /** 已上架。 */
    ON,
    /** 已下架。 */
    OFF;

    /** 解析商品状态，调用方应先处理可选筛选条件的缺省值。 */
    public static ProductStatusEnum from(String code) {
        for (ProductStatusEnum status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
    }
}
