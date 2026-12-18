package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

public record Price(long cents) {
    public Price {
        if (cents <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "价格必须为正整数（分）");
        }
    }
}
