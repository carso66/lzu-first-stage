package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerRepositoryImplTest {

    private static final long SELLER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;

    private final SellerMapper sellerMapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(sellerMapper);

    private SellerPO existingSellerPO() {
        SellerPO po = new SellerPO();
        po.setId(SELLER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("old-name");
        po.setPhone("13800000001");
        po.setShopName("old-shop");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        return po;
    }

    @Test
    void shouldSaveNewSellerAndAssignGeneratedId() {
        // Arrange
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("seller");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("shop");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        doAnswer(invocation -> {
            ((SellerPO) invocation.getArgument(0)).setId(SELLER_ID);
            return 1;
        }).when(sellerMapper).insert(any(SellerPO.class));

        // Act
        Seller saved = repository.save(seller);

        // Assert
        assertEquals(SELLER_ID, saved.getId());
        assertEquals(SELLER_ID, saved.getSellerInfo().getSellerId());
        assertEquals(ACCOUNT_ID, saved.getAccountInfo().getAccountId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(0, saved.getVersion());
        verify(sellerMapper).insert(any(SellerPO.class));
    }

    @Test
    void shouldFindSellerById() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        Seller seller = repository.findById(SELLER_ID).orElseThrow();

        // Assert
        assertEquals(SELLER_ID, seller.getId());
        assertEquals(ACCOUNT_ID, seller.getAccountInfo().getAccountId());
        assertEquals("old-shop", seller.getSellerInfo().getShopName());
    }

    @Test
    void shouldMapPaginatedSellerRecords() {
        // Arrange
        Page<SellerPO> page = new Page<>(2, 5);
        page.setRecords(List.of(existingSellerPO()));
        page.setTotal(8);
        when(sellerMapper.selectPage(
                org.mockito.ArgumentMatchers.<Page<SellerPO>>any(),
                org.mockito.ArgumentMatchers.<Wrapper<SellerPO>>any()))
                .thenReturn(page);

        // Act
        var result = repository.page(2, 5, "shop", UserStatusEnum.ENABLED.getCode());

        // Assert
        assertEquals(8, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(SELLER_ID, result.getList().get(0).getId());
    }

    @Test
    void shouldUpdateOnlyChangedProfileFields() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> seller.getSellerInfo().setShopName("new-shop"));

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO updated = captor.getValue();
        assertEquals(SELLER_ID, updated.getId());
        assertEquals("new-shop", updated.getShopName());
        assertNull(updated.getName());
        assertNull(updated.getPhone());
        assertNull(updated.getAccountId());
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    void shouldNotWriteWhenNoProfileFieldsChanged() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> seller.getSellerInfo().setShopName("old-shop"));

        // Assert
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldUpdateOnlyStatusField() {
        // Arrange
        // Act
        repository.updateStatus(SELLER_ID, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        assertEquals(SELLER_ID, captor.getValue().getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), captor.getValue().getStatus());
        assertNull(captor.getValue().getName());
        assertNotNull(captor.getValue().getUpdatedAt());
    }

    @Test
    void shouldThrowWhenUpdatingMissingSeller() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(SELLER_ID, seller -> seller.getSellerInfo().setName("new-name")));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldRejectSavingSellerThatAlreadyHasAnId() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(seller));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(sellerMapper);
    }
}
