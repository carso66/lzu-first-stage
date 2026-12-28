package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.infrastructure.db.entity.BuyerPO;
import com.xingyun.training.user.infrastructure.db.mapper.BuyerMapper;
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
 * <p> @description 单元测试：BuyerRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-02
 **/
class BuyerRepositoryImplTest {

    private static final long BUYER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int INITIAL_VERSION = 0;

    private final BuyerMapper buyerMapper = mock(BuyerMapper.class);
    private final BuyerRepositoryImpl repository = new BuyerRepositoryImpl(buyerMapper);

    /**
     * 构造数据库中已存在的买家持久化对象。
     */
    private BuyerPO existingBuyerPO() {
        BuyerPO po = new BuyerPO();
        po.setId(BUYER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("原买家名称");
        po.setPhone("13800000001");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    @Test
    void shouldFindByIdAndConvertPOToDomain() {
        // Arrange
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(existingBuyerPO());

        // Act
        Optional<Buyer> result = repository.findById(BUYER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(BUYER_ID, result.get().getId());
        assertEquals(BUYER_ID, result.get().getBuyerInfo().getBuyerId());
        assertEquals("原买家名称", result.get().getBuyerInfo().getName());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
        verify(buyerMapper).selectById(BUYER_ID);
    }

    @Test
    void shouldReturnEmptyWhenFindByIdFindsNothing() {
        // Arrange
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(null);

        // Act
        Optional<Buyer> result = repository.findById(BUYER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(buyerMapper).selectById(BUYER_ID);
    }

    @Test
    void shouldFindByAccountIdAndConvertPOToDomain() {
        // Arrange
        when(buyerMapper.selectOne(any())).thenReturn(existingBuyerPO());

        // Act
        Optional<Buyer> result = repository.findByAccountId(ACCOUNT_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(BUYER_ID, result.get().getId());
        assertEquals(ACCOUNT_ID, result.get().getAccountInfo().getAccountId());
        verify(buyerMapper).selectOne(any());
    }

    @Test
    void shouldReturnEmptyWhenFindByAccountIdFindsNothing() {
        // Arrange
        when(buyerMapper.selectOne(any())).thenReturn(null);

        // Act
        Optional<Buyer> result = repository.findByAccountId(ACCOUNT_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(buyerMapper).selectOne(any());
    }

    @Test
    void shouldPageAndConvertRecordsWithMetadata() {
        // Arrange
        Page<BuyerPO> mapperPage = new Page<>(1, 10);
        mapperPage.setRecords(List.of(existingBuyerPO()));
        mapperPage.setTotal(1L);
        when(buyerMapper.selectPage(ArgumentMatchers.<Page<BuyerPO>>any(),
                ArgumentMatchers.<Wrapper<BuyerPO>>any())).thenReturn(mapperPage);

        // Act
        PageResult<Buyer> result = repository.page(1, 10, "张三", 1);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals(BUYER_ID, result.getList().get(0).getId());
        assertEquals("原买家名称", result.getList().get(0).getBuyerInfo().getName());
        verify(buyerMapper).selectPage(ArgumentMatchers.<Page<BuyerPO>>any(),
                ArgumentMatchers.<Wrapper<BuyerPO>>any());
    }

    @Test
    void shouldPageWithBlankKeywordAndNullStatus() {
        // Arrange
        Page<BuyerPO> mapperPage = new Page<>(2, 5);
        mapperPage.setRecords(List.of());
        mapperPage.setTotal(0L);
        when(buyerMapper.selectPage(ArgumentMatchers.<Page<BuyerPO>>any(),
                ArgumentMatchers.<Wrapper<BuyerPO>>any())).thenReturn(mapperPage);

        // Act
        PageResult<Buyer> result = repository.page(2, 5, "   ", null);

        // Assert
        assertEquals(0L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertTrue(result.getList().isEmpty());
        verify(buyerMapper).selectPage(ArgumentMatchers.<Page<BuyerPO>>any(),
                ArgumentMatchers.<Wrapper<BuyerPO>>any());
    }

    @Test
    void shouldSaveBuyerAndBackfillIdAndAuditFields() {
        // Arrange
        when(buyerMapper.insert(any(BuyerPO.class))).thenAnswer(invocation -> {
            BuyerPO po = invocation.getArgument(0);
            po.setId(BUYER_ID);
            return 1;
        });
        Buyer buyer = new Buyer();
        buyer.getAccountInfo().setAccountId(ACCOUNT_ID);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());

        // Act
        Buyer saved = repository.save(buyer);

        // Assert
        ArgumentCaptor<BuyerPO> captor = ArgumentCaptor.forClass(BuyerPO.class);
        verify(buyerMapper).insert(captor.capture());
        BuyerPO po = captor.getValue();
        assertEquals(ACCOUNT_ID, po.getAccountId());
        assertEquals("张三", po.getName());
        assertEquals("13800000001", po.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), po.getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(), po.getCooperationStatus());
        assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
        assertNotNull(po.getCreatedAt());
        assertNotNull(po.getUpdatedAt());

        assertEquals(BUYER_ID, saved.getId());
        assertEquals(BUYER_ID, saved.getBuyerInfo().getBuyerId());
        assertEquals(po.getCreatedAt(), saved.getCreatedAt());
        assertEquals(po.getUpdatedAt(), saved.getUpdatedAt());
        assertEquals(po.getVersion(), saved.getVersion());
    }

    @Test
    void shouldRejectSaveWhenBuyerAlreadyHasId() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(BUYER_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(buyer));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(buyerMapper);
    }

    @Test
    void shouldRejectSaveWhenBuyerIsNull() {
        // Arrange
        Buyer buyer = null;

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(buyer));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(buyerMapper);
    }

    @Test
    void shouldUpdateOnlyChangedFieldsAndLeaveUnchangedFieldsNull() {
        // Arrange
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(existingBuyerPO());

        // Act
        repository.update(BUYER_ID, buyer -> {
            buyer.getBuyerInfo().setName("新买家名称");
            buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());
        });

        // Assert
        ArgumentCaptor<BuyerPO> captor = ArgumentCaptor.forClass(BuyerPO.class);
        verify(buyerMapper).selectById(BUYER_ID);
        verify(buyerMapper).updateById(captor.capture());

        BuyerPO updatedPo = captor.getValue();
        assertEquals(BUYER_ID, updatedPo.getId());
        assertEquals("新买家名称", updatedPo.getName());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(), updatedPo.getCooperationStatus());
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
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(existingBuyerPO());

        // Act
        repository.update(BUYER_ID, buyer -> {
            buyer.getBuyerInfo().setPhone("13900000002");
            buyer.getBuyerInfo().setStatus(UserStatusEnum.DISABLED);
        });

        // Assert
        ArgumentCaptor<BuyerPO> captor = ArgumentCaptor.forClass(BuyerPO.class);
        verify(buyerMapper).updateById(captor.capture());
        BuyerPO updatedPo = captor.getValue();
        assertEquals(BUYER_ID, updatedPo.getId());
        assertEquals("13900000002", updatedPo.getPhone());
        assertEquals(UserStatusEnum.DISABLED.getCode(), updatedPo.getStatus());
        assertNotNull(updatedPo.getUpdatedAt());
        assertNull(updatedPo.getName());
        assertNull(updatedPo.getCooperationStatus());
        assertNull(updatedPo.getAccountId());
        assertNull(updatedPo.getCreatedAt());
        assertNull(updatedPo.getVersion());
    }

    @Test
    void shouldSkipUpdateByIdWhenNoFieldsChanged() {
        // Arrange
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(existingBuyerPO());

        // Act
        repository.update(BUYER_ID, buyer -> {
            buyer.getBuyerInfo().setName("原买家名称");
        });

        // Assert
        verify(buyerMapper).selectById(BUYER_ID);
        verify(buyerMapper, never()).updateById(any(BuyerPO.class));
    }

    @Test
    void shouldThrowBuyerNotFoundWhenTargetDoesNotExist() {
        // Arrange
        when(buyerMapper.selectById(BUYER_ID)).thenReturn(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(BUYER_ID, buyer -> buyer.getBuyerInfo().setName("新名称")));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verify(buyerMapper).selectById(BUYER_ID);
        verify(buyerMapper, never()).updateById(any(BuyerPO.class));
    }

    @Test
    void shouldUpdateOnlyStatusFields() {
        // Arrange
        UserStatusEnum status = UserStatusEnum.DISABLED;

        // Act
        repository.updateStatus(BUYER_ID, status);

        // Assert
        ArgumentCaptor<BuyerPO> captor = ArgumentCaptor.forClass(BuyerPO.class);
        verify(buyerMapper).updateById(captor.capture());
        BuyerPO po = captor.getValue();
        assertEquals(BUYER_ID, po.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertNotNull(po.getUpdatedAt());
        assertNull(po.getAccountId());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getCooperationStatus());
        assertNull(po.getCreatedAt());
        assertNull(po.getVersion());
    }
}
