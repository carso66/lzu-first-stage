package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.Value;

/**
 * <p> @description SKU 单价值对象，以分为单位。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Value
public class Price {

    /** 单价，单位为分。 */
    Long cents;

    private Price(Long cents) {
        this.cents = cents;
    }

    /** 根据正整数分构造单价。 */
    public static Price of(Long cents) {
        if (cents == null || cents <= 0L) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return new Price(cents);
    }
}
