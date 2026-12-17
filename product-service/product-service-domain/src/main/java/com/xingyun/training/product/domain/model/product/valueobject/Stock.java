package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

/** 库存必须是非负整数。 */
public record Stock(Integer quantity) {
    public Stock {
        if (quantity == null || quantity < 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "库存必须是非负整数");
        }
    }
}
