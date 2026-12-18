package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 属性模板领域规则单测：同类目属性名不重。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateDomainServiceTest {

    @Test
    void assertNameUniqueRejectsDuplicate() {
        AttributeTemplate template = new AttributeTemplate();
        template.setName("颜色");
        BizException ex = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.assertNameUnique(List.of(template), "颜色"));
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void assertNameUniqueAllowsUnique() {
        AttributeTemplate template = new AttributeTemplate();
        template.setName("颜色");
        assertDoesNotThrow(() -> AttributeTemplateDomainService.assertNameUnique(List.of(template), "尺码"));
    }
}
