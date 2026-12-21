package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 属性模板写操作门面单元测试。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class AttributeTemplateCmdFacadeImplTest {

    @Mock
    private CategoryDomainFacade categoryDomainFacade;
    @Mock
    private AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    private AttributeTemplateCmdFacadeImpl cmdFacade;

    @BeforeEach
    void setUp() {
        cmdFacade = new AttributeTemplateCmdFacadeImpl(categoryDomainFacade, attributeTemplateDomainFacade);
    }

    @Test
    void createsAttributeTemplateAfterValidatingCategory() {
        // Arrange
        Category category = new Category();
        category.setId(3L);
        when(categoryDomainFacade.getById(3L)).thenReturn(category);

        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(3L);
        request.setName("颜色");
        request.setOptions(List.of("白色", "黑色"));
        request.setSkuDimension(true);
        request.setRequired(true);

        AttributeTemplate saved = new AttributeTemplate();
        saved.setId(1L);
        saved.setCategoryId(3L);
        saved.setName("颜色");
        saved.setOptions(List.of("白色", "黑色"));
        saved.setSkuDimension(true);
        saved.setRequired(true);
        when(attributeTemplateDomainFacade.create(any(AttributeTemplate.class))).thenReturn(saved);

        // Act
        AttributeTemplateResponse response = cmdFacade.createAttributeTemplate(request);

        // Assert
        verify(categoryDomainFacade).getById(3L);
        verify(attributeTemplateDomainFacade).create(any(AttributeTemplate.class));
        assertEquals(1L, response.getId());
        assertTrue(response.getRequired());
        assertTrue(response.getSkuDimension());
    }

    @Test
    void abortsCreationWhenCategoryMissing() {
        // Arrange
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(99L);
        request.setName("颜色");
        when(categoryDomainFacade.getById(99L))
                .thenThrow(new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));

        // Act
        BizException exception = assertThrows(BizException.class, () -> cmdFacade.createAttributeTemplate(request));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, exception.getErrorCode());
        verifyNoInteractions(attributeTemplateDomainFacade);
    }
}
