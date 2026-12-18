package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 价格值对象：以“分”为单位包装金额，构造时校验非负。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@NoArgsConstructor
public class Price {

    /** 金额（分），禁止为负 */
    private Long value;

    /**
     * 以分构造价格值对象。
     *
     * @param value 金额（分）
     */
    public Price(Long value) {
        if (value == null || value < 0) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR, "价格不能为负");
        }
        this.value = value;
    }

    /**
     * 以分构造价格值对象。
     */
    public static Price of(Long value) {
        return new Price(value);
    }
}