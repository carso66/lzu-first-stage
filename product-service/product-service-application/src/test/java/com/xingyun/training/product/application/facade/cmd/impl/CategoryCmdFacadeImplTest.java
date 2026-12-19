package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 类目写门面测试：SERIALIZABLE 事务与冲突有界重试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryCmdFacadeImplTest {

    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final CategoryCmdFacadeImpl facade =
            new CategoryCmdFacadeImpl(categoryDomainFacade, transactionManager);

    @Test
    void updateUsesSerializableTransactionAndRetriesConcurrencyFailure() {
        // Arrange
        Category category = new Category();
        category.setId(1L);
        category.setParentId(0L);
        category.setName("服装");
        category.setLevel(1);
        category.setStatus(CommonStatus.ENABLED);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(categoryDomainFacade.update(1L, 0L, "男装", 1, CommonStatus.ENABLED))
                .thenThrow(new ConcurrencyFailureException("serialization conflict"))
                .thenReturn(category);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(0L);
        request.setName("男装");
        request.setSort(1);
        request.setStatus(1);

        // Act
        CategoryResponse response = facade.update(1L, request);

        // Assert
        assertEquals("服装", response.getName());
        verify(categoryDomainFacade, times(2)).update(1L, 0L, "男装", 1, CommonStatus.ENABLED);
        ArgumentCaptor<TransactionDefinition> captor = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager, times(2)).getTransaction(captor.capture());
        assertEquals(TransactionDefinition.ISOLATION_SERIALIZABLE,
                captor.getValue().getIsolationLevel());
    }

    @Test
    void updateDoesNotRetryContractConflict() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(categoryDomainFacade.update(anyLong(), any(), any(), any(), any()))
                .thenThrow(new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName("重复");

        BizException exception = assertThrows(BizException.class, () -> facade.update(1L, request));

        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), exception.getCode());
        verify(categoryDomainFacade, times(1)).update(anyLong(), any(), any(), any(), any());
    }
}
