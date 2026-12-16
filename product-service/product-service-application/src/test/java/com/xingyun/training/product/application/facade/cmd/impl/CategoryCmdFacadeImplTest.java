package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：CategoryCmdFacadeImplTest，覆盖 Request->Domain 转换、属性存在性校验与事务位置。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryCmdFacadeImplTest {

    private static final long CATEGORY_ID = 3L;
    private static final long PARENT_ID = 2L;
    private static final long COLOR_ID = 7L;
    private static final long SIZE_ID = 8L;
    private static final String NAME = "女装";

    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final CategoryCmdFacadeImpl facade =
            new CategoryCmdFacadeImpl(categoryDomainFacade, attributeTemplateDomainFacade);

    private static Category category(long id, long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setName(NAME);
        category.setStatus(1);
        return category;
    }

    private static AttributeTemplate template(long id, String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(id);
        template.setName(name);
        template.setOptions(List.of("白", "黑"));
        return template;
    }

    private static CategoryAttributeBindRequest bind(long attributeId, Boolean required, Integer sort) {
        CategoryAttributeBindRequest request = new CategoryAttributeBindRequest();
        request.setAttributeId(attributeId);
        request.setRequired(required);
        request.setSort(sort);
        return request;
    }

    private static CategoryAttributesSaveRequest saveRequest(CategoryAttributeBindRequest... binds) {
        CategoryAttributesSaveRequest request = new CategoryAttributesSaveRequest();
        request.setCategoryId(CATEGORY_ID);
        request.setAttributes(Arrays.asList(binds));
        return request;
    }

    @Test
    void createShouldDelegateAndMapResponse() {
        // Arrange
        when(categoryDomainFacade.create(any(Category.class))).thenReturn(category(CATEGORY_ID, PARENT_ID, 2));
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName(NAME);
        request.setParentId(PARENT_ID);

        // Act
        CategoryResponse response = facade.create(request);

        // Assert
        assertEquals(CATEGORY_ID, response.getId());
        assertEquals(NAME, response.getName());
        assertEquals(2, response.getLevel());
        verify(categoryDomainFacade).create(any(Category.class));
    }

    @Test
    void updateShouldDelegateAndMapResponse() {
        // Arrange
        when(categoryDomainFacade.update(any(Category.class))).thenReturn(category(CATEGORY_ID, PARENT_ID, 2));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(CATEGORY_ID);
        request.setParentId(PARENT_ID);

        // Act
        CategoryResponse response = facade.update(request);

        // Assert
        assertEquals(CATEGORY_ID, response.getId());
        verify(categoryDomainFacade).update(any(Category.class));
    }

    @Test
    void saveAttributesShouldRejectMissingCategory() {
        // Arrange
        when(categoryDomainFacade.getById(CATEGORY_ID, false))
                .thenThrow(new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.saveAttributes(saveRequest(bind(COLOR_ID, true, 0))));

        // Assert：类目不存在必须先于属性校验返回 4001
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(attributeTemplateDomainFacade);
        verify(categoryDomainFacade, never()).overwriteAttributes(anyLong(), anyList());
    }

    @Test
    void saveAttributesShouldRejectUnknownAttribute() {
        // Arrange：请求 2 个属性，属性池只查到 1 个
        when(categoryDomainFacade.getById(CATEGORY_ID, false)).thenReturn(category(CATEGORY_ID, 0L, 1));
        when(attributeTemplateDomainFacade.findByIds(List.of(COLOR_ID, SIZE_ID)))
                .thenReturn(List.of(template(COLOR_ID, "颜色")));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.saveAttributes(saveRequest(bind(COLOR_ID, true, 0), bind(SIZE_ID, false, 1))));

        // Assert
        assertEquals(ProductServiceErrorCode.NOT_FOUND.getCode(), ex.getCode());
        verify(categoryDomainFacade, never()).overwriteAttributes(anyLong(), anyList());
    }

    @Test
    void saveAttributesShouldOverwriteAndEnrichResponse() {
        // Arrange
        when(categoryDomainFacade.getById(CATEGORY_ID, false)).thenReturn(category(CATEGORY_ID, 0L, 1));
        when(attributeTemplateDomainFacade.findByIds(List.of(COLOR_ID, SIZE_ID)))
                .thenReturn(List.of(template(COLOR_ID, "颜色"), template(SIZE_ID, "尺码")));

        // Act
        List<CategoryAttributeResponse> response = facade.saveAttributes(
                saveRequest(bind(COLOR_ID, true, 0), bind(SIZE_ID, false, 1)));

        // Assert
        assertEquals(2, response.size());
        assertEquals(COLOR_ID, response.get(0).getAttributeId());
        assertEquals("颜色", response.get(0).getAttributeName());
        assertEquals("尺码", response.get(1).getAttributeName());
        verify(categoryDomainFacade).overwriteAttributes(eq(CATEGORY_ID), anyList());
    }

    @Test
    void writeMethodsShouldBeTransactional() throws NoSuchMethodException {
        assertTrue(CategoryCmdFacadeImpl.class
                .getMethod("create", CategoryCreateRequest.class).isAnnotationPresent(Transactional.class));
        assertTrue(CategoryCmdFacadeImpl.class
                .getMethod("update", CategoryUpdateRequest.class).isAnnotationPresent(Transactional.class));
        assertTrue(CategoryCmdFacadeImpl.class
                .getMethod("saveAttributes", CategoryAttributesSaveRequest.class)
                .isAnnotationPresent(Transactional.class));
    }
}
