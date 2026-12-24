package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单元测试：AttributeTemplateCmdFacadeImpl（角色守卫 + 新增属性模板）。
 */
class AttributeTemplateCmdFacadeImplTest {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final AttributeTemplateCmdFacadeImpl facade =
            new AttributeTemplateCmdFacadeImpl(attributeTemplateDomainFacade);

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private AttributeTemplateCreateRequest request() {
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(1L);
        request.setName("颜色");
        request.setOptions(List.of("红", "蓝"));
        request.setSkuDimension(true);
        request.setRequired(true);
        return request;
    }

    @Test
    void createShouldDelegateWhenRoleIsSeller() {
        AttributeTemplate saved = new AttributeTemplate();
        saved.setId(10L);
        saved.setCategoryId(1L);
        saved.setName("颜色");
        saved.setOptions(List.of("红", "蓝"));
        saved.setSkuDimension(true);
        saved.setRequired(true);
        when(attributeTemplateDomainFacade.create(any(AttributeTemplate.class))).thenReturn(saved);

        AttributeTemplateResponse response = facade.create(request());

        assertEquals(10L, response.getId());
        assertEquals("颜色", response.getName());
        verify(attributeTemplateDomainFacade).create(any(AttributeTemplate.class));
    }

    @Test
    void createShouldThrowForbiddenWhenRoleIsBuyer() {
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        BizException ex = assertThrows(BizException.class, () -> facade.create(request()));

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(attributeTemplateDomainFacade);
    }
}
