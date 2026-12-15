package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：AttributeTemplateDomainServiceTest，覆盖属性池内名称唯一与默认值补齐。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateDomainServiceTest {

    @Test
    void checkNameUniqueShouldThrowWhenNameExists() {
        BizException ex = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.checkNameUnique(true));

        assertEquals(ProductServiceErrorCode.ATTRIBUTE_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void checkNameUniqueShouldPassWhenNameAbsent() {
        assertDoesNotThrow(() -> AttributeTemplateDomainService.checkNameUnique(false));
    }

    @Test
    void fillDefaultsShouldDefaultSkuDimensionToFalse() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setName("颜色");

        // Act
        AttributeTemplate result = AttributeTemplateDomainService.fillDefaults(template);

        // Assert
        assertSame(template, result);
        assertFalse(result.getSkuDimension());
    }

    @Test
    void fillDefaultsShouldKeepExplicitTrue() {
        AttributeTemplate template = new AttributeTemplate();
        template.setSkuDimension(Boolean.TRUE);

        AttributeTemplate result = AttributeTemplateDomainService.fillDefaults(template);

        assertTrue(result.getSkuDimension());
    }

    @Test
    void fillDefaultsShouldRejectNullTemplate() {
        BizException ex = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.fillDefaults(null));

        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}
