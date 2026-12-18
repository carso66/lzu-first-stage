package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

public record Stock(int quantity) {
    public Stock {
        if (quantity < 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "库存不能为负数");
        }
    }
}
