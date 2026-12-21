package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 库存值对象测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class StockTest {

    @Test
    void acceptsZeroAndPositive() {
        // Act + Assert
        assertEquals(0, Stock.of(0).getQuantity());
        assertEquals(10, Stock.of(10).getQuantity());
    }

    @Test
    void rejectsNullAndNegative() {
        // Act + Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> Stock.of(null)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> Stock.of(-1)).getCode());
    }
}
