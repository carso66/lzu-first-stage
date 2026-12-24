package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单元测试：CategoryCmdFacadeImpl（创建/更新防环重名），按 AAA 组织。
 */
class CategoryCmdFacadeImplTest {

    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final CategoryCmdFacadeImpl facade = new CategoryCmdFacadeImpl(categoryDomainFacade);

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private Category category(long id, long parentId, String name) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(parentId == 0L ? 1 : 2);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    @Test
    void createShouldReturnMappedResponse() {
        // Arrange
        when(categoryDomainFacade.create(any(Category.class))).thenReturn(category(1L, 0L, "手机"));

        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName(" 手机 ");
        request.setParentId(null);
        request.setSort(0);
        request.setStatus(1);

        // Act
        CategoryResponse response = facade.create(request);

        // Assert
        assertEquals(1L, response.getId());
        assertEquals("手机", response.getName());
        assertEquals(1, response.getStatus());
        assertEquals(1, response.getLevel());
    }

    @Test
    void updateShouldRenameAndDelegate() {
        // Arrange
        Category existing = category(1L, 0L, "旧名");
        when(categoryDomainFacade.getById(1L)).thenReturn(existing);
        when(categoryDomainFacade.findAll()).thenReturn(List.of(existing));
        when(categoryDomainFacade.existsSiblingName(0L, "新名", 1L)).thenReturn(false);
        doAnswer(invocation -> {
            Consumer<Category> consumer = invocation.getArgument(1);
            consumer.accept(existing);
            return null;
        }).when(categoryDomainFacade).update(anyLong(), any());

        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" 新名 ");

        // Act
        CategoryResponse response = facade.update(1L, request);

        // Assert
        assertEquals("新名", response.getName());
    }

    @Test
    void updateShouldThrowWhenSiblingNameExists() {
        // Arrange
        Category existing = category(1L, 0L, "旧名");
        when(categoryDomainFacade.getById(1L)).thenReturn(existing);
        when(categoryDomainFacade.findAll()).thenReturn(List.of(existing));
        when(categoryDomainFacade.existsSiblingName(0L, "新名", 1L)).thenReturn(true);

        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName("新名");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void updateShouldThrowWhenCycleDetected() {
        // Arrange
        Category existing = category(1L, 0L, "节点");
        when(categoryDomainFacade.getById(1L)).thenReturn(existing);
        when(categoryDomainFacade.findAll()).thenReturn(List.of(existing));

        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(1L);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void createShouldThrowForbiddenWhenRoleIsBuyer() {
        // Arrange
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("手机");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(categoryDomainFacade);
    }

    @Test
    void updateShouldThrowForbiddenWhenRoleIsBuyer() {
        // Arrange
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName("新名");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(categoryDomainFacade);
    }
}
