package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.Value;

/**
 * 价格值对象，单位为分。
 */
//Lombok注解创建不可变对象
@Value
public class Price {

    Long value;

    private Price(Long value) {
        this.value = value;
    }

    public static Price of(Long value) {
        if (value == null || value <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        return new Price(value);
    }
}