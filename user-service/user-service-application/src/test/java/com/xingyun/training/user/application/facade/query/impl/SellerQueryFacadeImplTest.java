package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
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
 * <p> @description 单元测试：SellerQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerQueryFacadeImplTest {

    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final SellerQueryFacadeImpl facade = new SellerQueryFacadeImpl(sellerDomainFacade);

    private Seller seller() {
        Seller seller = new Seller();
        seller.setId(1L);
        seller.setCreatedAt(1730000000000L);
        seller.getAccountInfo().setAccountId(2L);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void detailShouldReturnMappedResponse() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "SELLER", "李四"));
        when(sellerDomainFacade.getById(1L)).thenReturn(seller());

        // Act
        SellerResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getSellerId());
        assertEquals(2L, response.getAccountId());
        assertEquals("李四", response.getName());
        assertEquals("138****0002", response.getPhone());
        assertEquals("兰州优选旗舰店", response.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals(1730000000000L, response.getCreatedAt());
        verify(sellerDomainFacade).getById(1L);
    }

    @Test
    void detailShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void detailShouldRejectWhenOperatingOthersSeller() {
        // Arrange
        UserContextHolder.set(new UserContext(3L, 3L, "SELLER", "赵六"));
        when(sellerDomainFacade.getById(1L)).thenReturn(seller());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(sellerDomainFacade).getById(1L);
    }

    @Test
    void pageShouldNormalizeAndDelegate() {
        // Arrange
        when(sellerDomainFacade.page(1, 10, "keyword", null))
                .thenReturn(PageResult.of(List.of(seller()), 1L, 1, 10));

        // Act
        PageResult<SellerResponse> result = facade.page(0, 0, " keyword ", null);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("李四", result.getList().get(0).getName());
        assertEquals("138****0002", result.getList().get(0).getPhone());
        verify(sellerDomainFacade).page(1, 10, "keyword", null);
    }

    @Test
    void pageShouldRejectInvalidStatus() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.page(1, 10, null, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
    }
}
