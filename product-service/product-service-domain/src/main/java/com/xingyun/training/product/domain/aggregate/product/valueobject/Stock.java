package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.Value;

/**
 * <p> @description SKU 库存数量值对象。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Value
public class Stock {

    /** 库存数量，单位为件。 */
    Integer quantity;

    private Stock(Integer quantity) {
        this.quantity = quantity;
    }

    /** 根据非负整数构造库存数量。 */
    public static Stock of(Integer quantity) {
        if (quantity == null || quantity < 0) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return new Stock(quantity);
    }
}
