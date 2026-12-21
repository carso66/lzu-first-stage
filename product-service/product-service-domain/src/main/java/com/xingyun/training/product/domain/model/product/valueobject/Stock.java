package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.Value;

/**
 * 库存值对象，单位为件，允许零库存。
 */
@Value
public class Stock {

    Integer value;

    private Stock(Integer value) {
        this.value = value;
    }

    public static Stock of(Integer value) {
        if (value == null || value < 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        return new Stock(value);
    }
}
