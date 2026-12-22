package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.util.List;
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
 * @date : 2026-12-22
 **/
class SellerRepositoryImplTest {

    private static final long SELLER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;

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
        po.setPhone("13800000002");
        po.setShopName("兰州优选旗舰店");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000001000L);
        po.setVersion(0);
        return po;
    }

    @Test
    void shouldFindByIdAndConvertPOToDomain() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        Optional<Seller> result = repository.findById(SELLER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(SELLER_ID, result.get().getId());
        assertEquals(SELLER_ID, result.get().getSellerInfo().getSellerId());
        assertEquals("原卖家名称", result.get().getSellerInfo().getName());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
        verify(sellerMapper).selectById(SELLER_ID);
    }

    @Test
    void shouldReturnEmptyWhenFindByIdFindsNothing() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(null);

        // Act
        Optional<Seller> result = repository.findById(SELLER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(sellerMapper).selectById(SELLER_ID);
    }

    @Test
    void shouldFindByAccountIdAndConvertPOToDomain() {
        // Arrange
        when(sellerMapper.selectOne(any())).thenReturn(existingSellerPO());

        // Act
        Optional<Seller> result = repository.findByAccountId(ACCOUNT_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(SELLER_ID, result.get().getId());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
        verify(sellerMapper).selectOne(any());
    }

    @Test
    void shouldReturnEmptyWhenFindByAccountIdFindsNothing() {
        // Arrange
        when(sellerMapper.selectOne(any())).thenReturn(null);

        // Act
        Optional<Seller> result = repository.findByAccountId(ACCOUNT_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(sellerMapper).selectOne(any());
    }

    @Test
    void shouldPageAndConvertRecordsWithMetadata() {
        // Arrange
        Page<SellerPO> mapperPage = new Page<>(1, 10);
        mapperPage.setRecords(List.of(existingSellerPO()));
        mapperPage.setTotal(1L);
        when(sellerMapper.selectPage(ArgumentMatchers.<Page<SellerPO>>any(),
                ArgumentMatchers.<Wrapper<SellerPO>>any())).thenReturn(mapperPage);

        // Act
        PageResult<Seller> result = repository.page(1, 10, "李四", 1);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals(SELLER_ID, result.getList().get(0).getId());
        assertEquals("原卖家名称", result.getList().get(0).getSellerInfo().getName());
        verify(sellerMapper).selectPage(ArgumentMatchers.<Page<SellerPO>>any(),
                ArgumentMatchers.<Wrapper<SellerPO>>any());
    }

    @Test
    void shouldPageWithBlankKeywordAndNullStatus() {
        // Arrange
        Page<SellerPO> mapperPage = new Page<>(2, 5);
        mapperPage.setRecords(List.of());
        mapperPage.setTotal(0L);
        when(sellerMapper.selectPage(ArgumentMatchers.<Page<SellerPO>>any(),
                ArgumentMatchers.<Wrapper<SellerPO>>any())).thenReturn(mapperPage);

        // Act
        PageResult<Seller> result = repository.page(2, 5, "   ", null);

        // Assert
        assertEquals(0L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertTrue(result.getList().isEmpty());
        verify(sellerMapper).selectPage(ArgumentMatchers.<Page<SellerPO>>any(),
                ArgumentMatchers.<Wrapper<SellerPO>>any());
    }

    @Test
    void shouldSaveSellerAndBackfillIdAndAuditFields() {
        // Arrange
        when(sellerMapper.insert(any(SellerPO.class))).thenAnswer(invocation -> {
            SellerPO po = invocation.getArgument(0);
            po.setId(SELLER_ID);
            return 1;
        });
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        // Act
        Seller saved = repository.save(seller);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).insert(captor.capture());
        SellerPO po = captor.getValue();
        assertEquals(ACCOUNT_ID, po.getAccountId());
        assertEquals("李四", po.getName());
        assertEquals("13800000002", po.getPhone());
        assertEquals("兰州优选旗舰店", po.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), po.getStatus());
        assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
        assertNotNull(po.getCreatedAt());
        assertNotNull(po.getUpdatedAt());

        assertEquals(SELLER_ID, saved.getId());
        assertEquals(SELLER_ID, saved.getSellerInfo().getSellerId());
        assertEquals(po.getCreatedAt(), saved.getCreatedAt());
        assertEquals(po.getUpdatedAt(), saved.getUpdatedAt());
        assertEquals(po.getVersion(), saved.getVersion());
    }

    @Test
    void shouldUpdateOnlyChangedFieldsAndLeaveUnchangedFieldsNull() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> {
            seller.getSellerInfo().setName("新卖家名称");
            seller.getSellerInfo().setShopName("新店铺");
        });

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).selectById(SELLER_ID);
        verify(sellerMapper).updateById(captor.capture());

        SellerPO updatedPo = captor.getValue();
        assertEquals(SELLER_ID, updatedPo.getId());
        assertEquals("新卖家名称", updatedPo.getName());
        assertEquals("新店铺", updatedPo.getShopName());
        assertNotNull(updatedPo.getUpdatedAt());
        assertNull(updatedPo.getPhone());
        assertNull(updatedPo.getStatus());
        assertNull(updatedPo.getAccountId());
        assertNull(updatedPo.getCreatedAt());
        assertNull(updatedPo.getVersion());
    }

    @Test
    void shouldUpdateOnlyChangedPhoneAndStatusFields() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> {
            seller.getSellerInfo().setPhone("13900000003");
            seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        });

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO updatedPo = captor.getValue();
        assertEquals(SELLER_ID, updatedPo.getId());
        assertEquals("13900000003", updatedPo.getPhone());
        assertEquals(UserStatusEnum.DISABLED.getCode(), updatedPo.getStatus());
        assertNotNull(updatedPo.getUpdatedAt());
        assertNull(updatedPo.getName());
        assertNull(updatedPo.getShopName());
        assertNull(updatedPo.getAccountId());
        assertNull(updatedPo.getCreatedAt());
        assertNull(updatedPo.getVersion());
    }

    @Test
    void shouldSkipUpdateByIdWhenNoFieldsChanged() {
        // Arrange
        when(sellerMapper.selectById(SELLER_ID)).thenReturn(existingSellerPO());

        // Act
        repository.update(SELLER_ID, seller -> seller.getSellerInfo().setName("原卖家名称"));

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
    void shouldUpdateOnlyStatusFields() {
        // Arrange
        UserStatusEnum status = UserStatusEnum.DISABLED;

        // Act
        repository.updateStatus(SELLER_ID, status);

        // Assert
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(sellerMapper).updateById(captor.capture());
        SellerPO po = captor.getValue();
        assertEquals(SELLER_ID, po.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertNotNull(po.getUpdatedAt());
        assertNull(po.getAccountId());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getShopName());
        assertNull(po.getCreatedAt());
        assertNull(po.getVersion());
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
    void shouldRejectSaveWhenSellerIsNull() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(null));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(sellerMapper);
    }
}
