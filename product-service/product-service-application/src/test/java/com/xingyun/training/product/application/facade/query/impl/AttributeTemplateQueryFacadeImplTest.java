package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * <p> @description 属性模板读操作门面单元测试。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class AttributeTemplateQueryFacadeImplTest {

    @Mock
    private AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    private AttributeTemplateQueryFacadeImpl queryFacade;

    @BeforeEach
    void setUp() {
        queryFacade = new AttributeTemplateQueryFacadeImpl(attributeTemplateDomainFacade);
    }

    @Test
    void listsTemplatesConvertedToResponses() {
        // Arrange
        AttributeTemplate color = new AttributeTemplate();
        color.setId(1L);
        color.setCategoryId(3L);
        color.setName("颜色");
        color.setOptions(List.of("白色", "黑色"));
        color.setSkuDimension(true);
        color.setRequired(true);
        when(attributeTemplateDomainFacade.list(3L)).thenReturn(List.of(color));

        // Act
        List<AttributeTemplateResponse> result = queryFacade.listAttributeTemplates(3L);

        // Assert
        assertEquals(1, result.size());
        assertEquals("颜色", result.get(0).getName());
        assertTrue(result.get(0).getRequired());
        assertTrue(result.get(0).getSkuDimension());
    }
}
