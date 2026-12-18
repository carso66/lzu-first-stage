package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SellerRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-02
 **/
class SellerRepositoryImplTest {

    private static final long SELLER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int INITIAL_VERSION = 0;

    private final SellerMapper sellerMapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(sellerMapper);

    /**
     * 构造数据库中已存在的卖家持久化对象。
     */
    private SellerPO existingSellerPO() {
        SellerPO po = new SellerPO();
        po.setId(SELLER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("原卖家名称");
        po.setPhone("13800000001");
        po.setShopName("原店铺名称");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    @Test
    void shouldUpdateOnlyChangedFieldsAndLeaveUnchangedFieldsNull() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> {
            seller.getSellerInfo().setName("新卖家名称");
            seller.getSellerInfo().setShopName("新店铺名称");
        });

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).selectById(SELLER_ID);
        verify(sellerMapper).updateById(captor.capture());

        SellerPO updatedPo = captor.getValue();
        assertEquals(SELLER_ID, updatedPo.getId());
        assertEquals("新卖家名称", updatedPo.getName());
        assertEquals("新店铺名称", updatedPo.getShopName());
        assertNotNull(updatedPo.getUpdatedAt());
        assertNull(updatedPo.getPhone());
        assertNull(updatedPo.getStatus());
        assertNull(updatedPo.getAccountId());
        assertNull(updatedPo.getCreatedAt());
        assertNull(updatedPo.getVersion());
    }

    @Test
    void shouldSkipUpdateByIdWhenNoFieldsChanged() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> {
            seller.getSellerInfo().setName("原卖家名称");
        });

        // Assert
        verify(sellerMapper).selectById(SELLER_ID);
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldThrowSellerNotFoundWhenTargetDoesNotExist() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(SELLER_ID, seller -> seller.getSellerInfo().setName("新名称")));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerMapper).selectById(SELLER_ID);
        verify(sellerMapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void shouldRejectSaveWhenSellerAlreadyHasId() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(seller));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(sellerMapper);
    }

    @Test
    void shouldSaveAndBackfillPrimaryKeyAndAuditFields() {
        // Arrange
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        when(sellerMapper.insert(any(SellerPO.class))).thenAnswer(invocation -> {
            SellerPO po = invocation.getArgument(0);
            po.setId(SELLER_ID);
            return 1;
        });

        // Act
        Seller saved = repository.save(seller);

        // Assert
        assertEquals(SELLER_ID, saved.getId());
        assertEquals(SELLER_ID, saved.getSellerInfo().getSellerId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(INITIAL_VERSION, saved.getVersion());

        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).insert(captor.capture());
        SellerPO insertedPo = captor.getValue();
        assertEquals(ACCOUNT_ID, insertedPo.getAccountId());
        assertEquals("李四", insertedPo.getName());
        assertEquals("13800000002", insertedPo.getPhone());
        assertEquals("兰州优选旗舰店", insertedPo.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), insertedPo.getStatus());
        assertEquals(INITIAL_VERSION, insertedPo.getVersion());
        assertNotNull(insertedPo.getCreatedAt());
        assertNotNull(insertedPo.getUpdatedAt());
    }

    @Test
    void shouldFindById() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        Optional<Seller> result = repository.findById(SELLER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(SELLER_ID, result.get().getId());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
        assertEquals("原卖家名称", result.get().getSellerInfo().getName());
        verify(sellerMapper).selectById(SELLER_ID);
    }

    @Test
    void shouldReturnEmptyWhenFindByIdNotFound() {
        // Arrange
        when(sellerMapper.selectById(999L)).thenReturn(null);

        // Act / Assert
        assertTrue(repository.findById(999L).isEmpty());
    }

    @Test
    void shouldFindByAccountId() {
        // Arrange
        when(sellerMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existingSellerPO());

        // Act
        Optional<Seller> result = repository.findByAccountId(ACCOUNT_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(SELLER_ID, result.get().getId());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
    }

    @Test
    void shouldUpdateStatus() {
        // Act
        repository.updateStatus(SELLER_ID, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO po = captor.getValue();
        assertEquals(SELLER_ID, po.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertNotNull(po.getUpdatedAt());
    }
}
