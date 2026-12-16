package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AttributeTemplateCmdFacadeImplTest。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateCmdFacadeImplTest {

    private static final long ATTRIBUTE_ID = 7L;
    private static final String NAME = "颜色";

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final AttributeTemplateCmdFacadeImpl facade =
            new AttributeTemplateCmdFacadeImpl(attributeTemplateDomainFacade);

    @Test
    void createShouldDelegateAndMapResponse() {
        // Arrange
        AttributeTemplate saved = new AttributeTemplate();
        saved.setId(ATTRIBUTE_ID);
        saved.setName(NAME);
        saved.setOptions(List.of("白", "黑"));
        saved.setSkuDimension(Boolean.TRUE);
        when(attributeTemplateDomainFacade.create(any(AttributeTemplate.class))).thenReturn(saved);
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setName(NAME);
        request.setOptions(List.of("白", "黑"));

        // Act
        AttributeTemplateResponse response = facade.create(request);

        // Assert
        assertEquals(ATTRIBUTE_ID, response.getId());
        assertEquals(NAME, response.getName());
        assertEquals(2, response.getOptions().size());
        assertEquals(Boolean.TRUE, response.getSkuDimension());
        verify(attributeTemplateDomainFacade).create(any(AttributeTemplate.class));
    }

    @Test
    void createShouldBeTransactional() throws NoSuchMethodException {
        assertTrue(AttributeTemplateCmdFacadeImpl.class
                .getMethod("create", AttributeTemplateCreateRequest.class).isAnnotationPresent(Transactional.class));
    }
}
