package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：BuyerQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class BuyerQueryFacadeImplTest {

    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final BuyerQueryFacadeImpl facade = new BuyerQueryFacadeImpl(buyerDomainFacade);

    private Buyer buyer() {
        Buyer buyer = new Buyer();
        buyer.setId(1L);
        buyer.getAccountInfo().setAccountId(2L);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void detailShouldReturnMappedResponse() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        // Act
        BuyerResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getBuyerId());
        assertEquals(2L, response.getAccountId());
        assertEquals("张三", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(), response.getCooperationStatus());
        verify(buyerDomainFacade).getById(1L);
    }

    @Test
    void detailShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void detailShouldRejectWhenOperatingOthersBuyer() {
        // Arrange
        UserContextHolder.set(new UserContext(3L, 3L, "BUYER", "王五"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(buyerDomainFacade).getById(1L);
    }

    @Test
    void pageShouldNormalizeAndDelegate() {
        // Arrange
        when(buyerDomainFacade.page(1, 10, "keyword", null))
                .thenReturn(PageResult.of(List.of(buyer()), 1L, 1, 10));

        // Act
        PageResult<BuyerResponse> result = facade.page(0, 0, " keyword ", null);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("张三", result.getList().get(0).getName());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(buyerDomainFacade).page(1, 10, "keyword", null);
    }

    @Test
    void pageShouldRejectInvalidStatus() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.page(1, 10, null, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
    }
}
