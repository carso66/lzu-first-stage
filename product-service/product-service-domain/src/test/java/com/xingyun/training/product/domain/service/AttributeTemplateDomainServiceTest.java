package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：AttributeTemplateDomainServiceTest。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class AttributeTemplateDomainServiceTest {

    @Test
    void assertNameAvailablePassesWhenNotExists() {
        // Arrange
        boolean nameExists = false;

        // Act & Assert
        assertDoesNotThrow(() -> AttributeTemplateDomainService.assertNameAvailable(nameExists));
    }

    @Test
    void assertNameAvailableRejectsConflict() {
        // Arrange
        boolean nameExists = true;

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.assertNameAvailable(nameExists));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT, ex.getErrorCode());
    }
}
