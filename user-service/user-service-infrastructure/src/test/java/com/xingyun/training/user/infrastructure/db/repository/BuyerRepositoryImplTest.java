package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.infrastructure.db.entity.BuyerPO;
import com.xingyun.training.user.infrastructure.db.mapper.BuyerMapper;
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
    void shouldUpdateOnlyStatusField() {
        // Act
        repository.updateStatus(BUYER_ID, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<BuyerPO> captor = ArgumentCaptor.forClass(BuyerPO.class);
        verify(buyerMapper).updateById(captor.capture());
        BuyerPO update = captor.getValue();
        assertEquals(BUYER_ID, update.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), update.getStatus());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getAccountId());
        assertNull(update.getName());
        assertNull(update.getCooperationStatus());
    }

    @Test
    void shouldRejectNullStatusBeforeWriting() {
        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.updateStatus(BUYER_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(buyerMapper);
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
}
