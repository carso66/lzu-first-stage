package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 属性模板领域服务测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateDomainServiceTest {

    @Test
    void nameAvailablePassesWhenNoDuplicate() {
        assertDoesNotThrow(() -> AttributeTemplateDomainService.assertNameAvailable(false));
    }

    @Test
    void nameAvailableRejectsDuplicateWithConflict() {
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(),
                assertThrows(BizException.class,
                        () -> AttributeTemplateDomainService.assertNameAvailable(true)).getCode());
    }

    @Test
    void categoryMustExist() {
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> AttributeTemplateDomainService.assertCategoryExists(false)).getCode());
        assertDoesNotThrow(() -> AttributeTemplateDomainService.assertCategoryExists(true));
    }
}
