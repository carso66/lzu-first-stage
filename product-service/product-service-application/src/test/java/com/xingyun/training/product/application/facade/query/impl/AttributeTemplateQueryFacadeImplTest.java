package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AttributeTemplateQueryFacadeImplTest，覆盖 keyword 归一与响应映射。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateQueryFacadeImplTest {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final AttributeTemplateQueryFacadeImpl facade =
            new AttributeTemplateQueryFacadeImpl(attributeTemplateDomainFacade);

    private static AttributeTemplateListRequest request(String keyword) {
        AttributeTemplateListRequest request = new AttributeTemplateListRequest();
        request.setKeyword(keyword);
        return request;
    }

    @Test
    void listShouldTrimKeywordAndMapResponse() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setId(7L);
        template.setName("颜色");
        template.setOptions(List.of("白", "黑"));
        when(attributeTemplateDomainFacade.list("颜")).thenReturn(List.of(template));

        // Act
        List<AttributeTemplateResponse> response = facade.list(request("  颜  "));

        // Assert
        assertEquals(1, response.size());
        assertEquals("颜色", response.get(0).getName());
        assertEquals(2, response.get(0).getOptions().size());
        verify(attributeTemplateDomainFacade).list("颜");
    }

    @Test
    void listShouldTreatBlankKeywordAsNoFilter() {
        // Arrange
        when(attributeTemplateDomainFacade.list(null)).thenReturn(List.of());

        // Act / Assert
        assertTrue(facade.list(request("   ")).isEmpty());
        verify(attributeTemplateDomainFacade).list(null);
    }
}
