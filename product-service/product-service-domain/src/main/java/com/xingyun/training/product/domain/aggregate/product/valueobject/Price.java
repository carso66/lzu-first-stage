package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 价格值对象：统一用 Long 表示「分」，禁止 double/float。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Price {

    /** 金额，单位：分 */
    private Long value;

    /**
     * 根据金额（分）构造价格值对象；null 或非正数抛 PRICE_INVALID。
     */
    public static Price of(Long value) {
        if (value == null || value <= 0) {
            throw new BizException(ProductServiceErrorCode.PRICE_INVALID);
        }
        return new Price(value);
    }
}
