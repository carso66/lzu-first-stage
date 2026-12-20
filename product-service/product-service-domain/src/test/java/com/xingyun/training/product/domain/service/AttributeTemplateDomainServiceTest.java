package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttributeTemplateDomainServiceTest {

    @Test
    void shouldAllowUnusedName() {
        assertDoesNotThrow(() -> AttributeTemplateDomainService.assertNameUnique(false));
    }

    @Test
    void shouldRejectDuplicateNameWithinCategory() {
        BizException error = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.assertNameUnique(true));
        assertEquals(ErrorCode.CONFLICT.getCode(), error.getCode());
    }
}
