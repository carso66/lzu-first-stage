package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：BuyerQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
class BuyerQueryFacadeImplTest {

    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final BuyerQueryFacadeImpl facade = new BuyerQueryFacadeImpl(buyerDomainFacade);

    @Test
    void shouldMapBuyerPageToResponsesAndPreservePagingMetadata() {
        // Arrange
        Buyer buyer = buildBuyer(1L, 11L, "张三", "13800000001",
                UserStatusEnum.ENABLED, CooperationStatusEnum.IN_PROGRESS);
        Buyer another = buildBuyer(2L, 22L, "李四", "13900000002",
                UserStatusEnum.DISABLED, CooperationStatusEnum.TERMINATED);
        when(buyerDomainFacade.page(1, 10, "张", 1))
                .thenReturn(PageResult.of(List.of(buyer, another), 2L, 1, 10));

        // Act
        PageResult<BuyerResponse> result = facade.page(1, 10, "张", 1);

        // Assert
        verify(buyerDomainFacade).page(1, 10, "张", 1);
        assertEquals(2L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(2, result.getList().size());

        BuyerResponse first = result.getList().get(0);
        assertEquals(1L, first.getBuyerId());
        assertEquals(11L, first.getAccountId());
        assertEquals("张三", first.getName());
        assertEquals("138****0001", first.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), first.getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(), first.getCooperationStatus());

        BuyerResponse second = result.getList().get(1);
        assertEquals(2L, second.getBuyerId());
        assertEquals(22L, second.getAccountId());
        assertEquals("李四", second.getName());
        assertEquals("139****0002", second.getPhone());
        assertEquals(UserStatusEnum.DISABLED.getCode(), second.getStatus());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(), second.getCooperationStatus());
    }

    @Test
    void shouldReturnEmptyPageWhenDomainFacadeHasNoBuyers() {
        // Arrange
        when(buyerDomainFacade.page(2, 20, null, null))
                .thenReturn(PageResult.of(List.of(), 0L, 2, 20));

        // Act
        PageResult<BuyerResponse> result = facade.page(2, 20, null, null);

        // Assert
        verify(buyerDomainFacade).page(2, 20, null, null);
        assertEquals(0L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
        assertTrue(result.getList().isEmpty());
    }

    @Test
    void shouldMapBuyerDetailToResponseWithMaskedPhone() {
        // Arrange
        Buyer buyer = buildBuyer(1L, 11L, "张三", "13800000001",
                UserStatusEnum.ENABLED, CooperationStatusEnum.IN_PROGRESS);
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer);

        // Act
        BuyerResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getBuyerId());
        assertEquals(11L, response.getAccountId());
        assertEquals("张三", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(), response.getCooperationStatus());
        verify(buyerDomainFacade).getById(1L);
    }

    @Test
    void shouldPropagateBuyerNotFoundWhenDetailMissing() {
        // Arrange
        when(buyerDomainFacade.getById(99L))
                .thenThrow(new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(99L));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verify(buyerDomainFacade).getById(99L);
    }

    /**
     * 构造测试用的买家聚合根。
     */
    private Buyer buildBuyer(Long id, Long accountId, String name, String phone,
                             UserStatusEnum status, CooperationStatusEnum cooperationStatus) {
        Buyer entity = new Buyer();
        entity.setId(id);
        entity.getAccountInfo().setAccountId(accountId);
        entity.getBuyerInfo().setName(name);
        entity.getBuyerInfo().setPhone(phone);
        entity.getBuyerInfo().setStatus(status);
        entity.getBuyerInfo().setCooperationStatus(cooperationStatus.getCode());
        return entity;
    }
}
