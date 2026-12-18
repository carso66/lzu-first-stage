package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Tests Seller repository persistence behavior. */
class SellerRepositoryImplTest {

    private static final long SELLER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;

    private final SellerMapper sellerMapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(sellerMapper);

    private SellerPO existingSellerPO() {
        SellerPO po = new SellerPO();
        po.setId(SELLER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("原卖家");
        po.setPhone("13800000001");
        po.setShopName("原店铺");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000001000L);
        po.setVersion(0);
        return po;
    }

    @Test
    void shouldUpdateOnlyChangedSellerFields() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> seller.getSellerInfo().setShopName("新店铺"));

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO update = captor.getValue();
        assertEquals(SELLER_ID, update.getId());
        assertEquals("新店铺", update.getShopName());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getAccountId());
        assertNull(update.getName());
        assertNull(update.getPhone());
        assertNull(update.getStatus());
        assertNull(update.getCreatedAt());
        assertNull(update.getVersion());
    }

    @Test
    void shouldNotWriteWhenSellerFieldsDidNotChange() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> seller.getSellerInfo().setName("原卖家"));

        // Assert
        verify(sellerMapper).selectById(SELLER_ID);
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldThrowSellerNotFoundWhenUpdatingMissingSeller() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(null);

        // Act
        BizException exception = assertThrows(BizException.class,
                () -> repository.update(SELLER_ID, seller -> seller.getSellerInfo().setName("新姓名")));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), exception.getCode());
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldUpdateOnlyStatusField() {
        // Act
        repository.updateStatus(SELLER_ID, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO update = captor.getValue();
        assertEquals(SELLER_ID, update.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), update.getStatus());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getAccountId());
        assertNull(update.getName());
        assertNull(update.getShopName());
    }

    @Test
    void shouldRejectNullStatusBeforeWriting() {
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> repository.updateStatus(SELLER_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerMapper);
    }

    @Test
    void shouldRejectSaveWhenSellerAlreadyHasId() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);

        // Act
        BizException exception = assertThrows(BizException.class, () -> repository.save(seller));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        verifyNoInteractions(sellerMapper);
    }
}
