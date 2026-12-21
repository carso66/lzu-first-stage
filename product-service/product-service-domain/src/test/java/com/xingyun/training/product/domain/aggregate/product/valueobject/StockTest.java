package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：StockTest（库存值对象非法值校验），按 AAA 组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class StockTest {

    @Test
    void shouldCreateStockWithValidValue() {
        Stock stock = new Stock(100);
        assertEquals(100, stock.getValue());
    }

    @Test
    void shouldCreateStockViaStaticFactory() {
        Stock stock = Stock.of(50);
        assertEquals(50, stock.getValue());
    }

    @Test
    void shouldThrowParamErrorWhenValueIsNull() {
        BizException ex = assertThrows(BizException.class, () -> new Stock(null));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowParamErrorWhenValueIsNegative() {
        BizException ex = assertThrows(BizException.class, () -> new Stock(-1));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldAcceptZeroValue() {
        Stock stock = new Stock(0);
        assertEquals(0, stock.getValue());
    }
}