package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 库存值对象：包装库存数量，构造时校验非负。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@NoArgsConstructor
public class Stock {

    /** 库存数量，禁止为负 */
    private Integer value;

    /**
     * 以库存数量构造库存值对象。
     *
     * @param value 库存数量
     */
    public Stock(Integer value) {
        if (value == null || value < 0) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR, "库存不能为负");
        }
        this.value = value;
    }

    /**
     * 以库存数量构造库存值对象。
     */
    public static Stock of(Integer value) {
        return new Stock(value);
    }
}