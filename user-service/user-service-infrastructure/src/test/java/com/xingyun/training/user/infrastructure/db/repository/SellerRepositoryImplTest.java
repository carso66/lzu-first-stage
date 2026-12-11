package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.service.SellerDomainService;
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
import static org.mockito.Mockito.*;

class SellerRepositoryImplTest {
    private final SellerMapper sellerMapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(sellerMapper);

    private SellerPO existingSellerPO() {
        SellerPO po = new SellerPO();
        po.setId(7L);
        po.setAccountId(70L);
        po.setName("商户甲");
        po.setPhone("13900001401");
        po.setShopName("原店名");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        return po;
    }

    @Test
    void shouldUpdateOnlyShopName() {
        // Arrange
        when(sellerMapper.selectById(7L)).thenReturn(existingSellerPO());

        // Act
        repository.update(7L, seller -> SellerDomainService.updateProfile(
                seller, null, null, "更新后的店名"
        ));

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO updated = captor.getValue();
        assertEquals(Long.valueOf(7L), updated.getId());
        assertEquals("更新后的店名", updated.getShopName());
        assertNotNull(updated.getUpdatedAt());
        assertNull(updated.getName());
        assertNull(updated.getPhone());
        assertNull(updated.getStatus());
        assertNull(updated.getAccountId());
        assertNull(updated.getCreatedAt());
        assertNull(updated.getVersion());
    }

    @Test
    void shouldThrowWhenProfileDoesNotChange() {
        // Arrange
        when(sellerMapper.selectById(7L)).thenReturn(existingSellerPO());

        // Act：空白姓名、null 手机号及相同店名均不改变资料。
        repository.update(7L, seller -> SellerDomainService.updateProfile(
                seller, " ", null, "原店名"));

        // Assert
        verify(sellerMapper).selectById(7L);
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldThrowWhenSellerDoesNotExist() {
        // Arrange
        when(sellerMapper.selectById(999L)).thenReturn(null);

        // Act
        BizException exception = assertThrows(BizException.class,
                () -> repository.update(999L, seller ->
                        SellerDomainService.updateProfile(seller, null, null, "新店名")));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), exception.getCode());
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldUpdateOnlyStatus() {
        // Act
        repository.updateStatus(7L, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO updated = captor.getValue();
        assertEquals(Long.valueOf(7L), updated.getId());
        assertEquals(Integer.valueOf(0), updated.getStatus());
        assertNotNull(updated.getUpdatedAt());
        assertNull(updated.getName());
        assertNull(updated.getPhone());
        assertNull(updated.getShopName());
        assertNull(updated.getAccountId());
        assertNull(updated.getCreatedAt());
        assertNull(updated.getVersion());  // 乐观锁版本号
    }
}