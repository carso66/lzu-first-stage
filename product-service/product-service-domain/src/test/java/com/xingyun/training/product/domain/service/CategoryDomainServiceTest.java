package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryDomainServiceTest {
    @Test
    void updateRejectsParentThatIsAChild() {
        // Arrange
        CategoryRepository repository = mock(CategoryRepository.class);
        Category current = new Category();
        current.setId(1L);
        current.setParentId(0L);
        Category child = new Category();
        child.setId(2L);
        child.setParentId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(current));
        when(repository.findById(2L)).thenReturn(Optional.of(child));
        Category request = new Category();
        request.setParentId(2L);

        // Act
        BizException error = assertThrows(BizException.class,
                () -> new CategoryDomainService(repository).update(1L, request));

        // Assert
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), error.getCode());
        verify(repository, never()).update(current);
    }
}
