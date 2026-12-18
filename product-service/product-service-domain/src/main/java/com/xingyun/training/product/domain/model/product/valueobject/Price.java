package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

/** 价格必须是正整数分。 */
public record Price(Long cents) {
    public Price {
        if (cents == null || cents <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "价格必须是正整数分");
        }
    }
}
