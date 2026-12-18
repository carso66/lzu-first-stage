package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：PriceTest（价格值对象非法值校验），按 AAA 组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class PriceTest {

    @Test
    void shouldCreatePriceWithValidValue() {
        Price price = new Price(100L);
        assertEquals(100L, price.getValue());
    }

    @Test
    void shouldCreatePriceViaStaticFactory() {
        Price price = Price.of(200L);
        assertEquals(200L, price.getValue());
    }

    @Test
    void shouldThrowParamErrorWhenValueIsNull() {
        BizException ex = assertThrows(BizException.class, () -> new Price(null));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowParamErrorWhenValueIsNegative() {
        BizException ex = assertThrows(BizException.class, () -> new Price(-1L));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldAcceptZeroValue() {
        Price price = new Price(0L);
        assertEquals(0L, price.getValue());
    }
}