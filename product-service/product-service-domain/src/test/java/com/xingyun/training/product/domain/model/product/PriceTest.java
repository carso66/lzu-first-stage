package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单价值对象测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class PriceTest {

    @Test
    void acceptsPositiveCents() {
        // Arrange + Act
        Price price = Price.of(9900L);

        // Assert
        assertEquals(9900L, price.getCents());
    }

    @Test
    void rejectsNullZeroAndNegative() {
        // Act + Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> Price.of(null)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> Price.of(0L)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> Price.of(-1L)).getCode());
    }
}
