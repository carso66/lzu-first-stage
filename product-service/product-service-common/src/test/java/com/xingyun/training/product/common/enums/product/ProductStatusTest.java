package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：ProductStatusTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class ProductStatusTest {

    @Test
    void shouldReturnOnWhenNameIsOn() {
        // Arrange & Act
        ProductStatus status = ProductStatus.from("on");

        // Assert
        assertEquals(ProductStatus.ON, status);
    }

    @Test
    void shouldReturnOffWhenNameIsOff() {
        // Arrange & Act
        ProductStatus status = ProductStatus.from("OFF");

        // Assert
        assertEquals(ProductStatus.OFF, status);
    }

    @Test
    void shouldReturnNullWhenValueIsNull() {
        // Arrange & Act
        ProductStatus status = ProductStatus.from(null);

        // Assert
        assertNull(status);
    }

    @Test
    void shouldReturnNullWhenValueIsBlank() {
        // Arrange & Act
        ProductStatus status = ProductStatus.from("   ");

        // Assert
        assertNull(status);
    }

    @Test
    void shouldThrowParamErrorWhenInvalid() {
        // Arrange & Act
        BizException ex = assertThrows(BizException.class, () -> ProductStatus.from("invalid"));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}