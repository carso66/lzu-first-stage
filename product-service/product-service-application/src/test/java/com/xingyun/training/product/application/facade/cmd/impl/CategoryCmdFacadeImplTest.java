package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 类目写操作门面单元测试。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class CategoryCmdFacadeImplTest {

    @Mock
    private CategoryDomainFacade categoryDomainFacade;

    private CategoryCmdFacadeImpl cmdFacade;

    @BeforeEach
    void setUp() {
        cmdFacade = new CategoryCmdFacadeImpl(categoryDomainFacade);
    }

    @Test
    void createsCategoryAndConvertsResponse() {
        // Arrange
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setParentId(0L);
        request.setName("  服装 ");
        request.setSort(1);
        Category saved = new Category();
        saved.setId(1L);
        saved.setParentId(0L);
        saved.setName("服装");
        saved.setLevel(1);
        saved.setSort(1);
        saved.setStatus(CommonStatusEnum.ENABLED);
        when(categoryDomainFacade.create(any(Category.class))).thenReturn(saved);

        // Act
        CategoryResponse response = cmdFacade.createCategory(request);

        // Assert
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryDomainFacade).create(captor.capture());
        assertEquals("服装", captor.getValue().getName());
        assertEquals(CommonStatusEnum.ENABLED, captor.getValue().getStatus());
        assertEquals(1L, response.getId());
        assertEquals(1, response.getStatus());
    }

    @Test
    void rejectsInvalidStatusWithoutCallingDomainFacade() {
        // Arrange
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("服装");
        request.setStatus(99);

        // Act
        BizException exception = assertThrows(BizException.class, () -> cmdFacade.createCategory(request));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, exception.getErrorCode());
        verifyNoInteractions(categoryDomainFacade);
    }

    @Test
    void updatesCategoryPreservingOmittedFields() {
        // Arrange
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setSort(5);
        Category updated = new Category();
        updated.setId(3L);
        updated.setParentId(2L);
        updated.setName("T恤");
        updated.setLevel(3);
        updated.setSort(5);
        updated.setStatus(CommonStatusEnum.ENABLED);
        when(categoryDomainFacade.getById(3L)).thenReturn(updated);

        // Act
        CategoryResponse response = cmdFacade.updateCategory(3L, request);

        // Assert
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Category>> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(categoryDomainFacade).update(eq(3L), captor.capture());
        Category target = new Category();
        target.setParentId(2L);
        target.setName("T恤");
        target.setSort(0);
        captor.getValue().accept(target);
        assertEquals(2L, target.getParentId());
        assertEquals("T恤", target.getName());
        assertEquals(5, target.getSort());
        assertEquals(5, response.getSort());
    }
}
