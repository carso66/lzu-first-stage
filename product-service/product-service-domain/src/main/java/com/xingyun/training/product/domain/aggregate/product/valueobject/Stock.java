package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 库存值对象：库存非负，扣减返回新值对象。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Stock {

    /** 库存数量 */
    private Integer value;

    /**
     * 根据库存数量构造库存值对象；null 或负数抛 STOCK_INVALID。
     */
    public static Stock of(Integer value) {
        if (value == null || value < 0) {
            throw new BizException(ProductServiceErrorCode.STOCK_INVALID);
        }
        return new Stock(value);
    }

    /**
     * 扣减库存并返回新库存值对象；数量非法抛 STOCK_INVALID，余量不足抛 STOCK_NOT_ENOUGH。
     */
    public Stock deduct(int quantity) {
        if (quantity <= 0) {
            throw new BizException(ProductServiceErrorCode.STOCK_INVALID);
        }
        if (value == null || value < quantity) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        return new Stock(value - quantity);
    }
}
