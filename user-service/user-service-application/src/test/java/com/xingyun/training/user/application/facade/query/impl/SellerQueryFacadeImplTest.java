package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SellerQueryFacadeImplTest {

    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final SellerQueryFacadeImpl facade = new SellerQueryFacadeImpl(sellerDomainFacade);

    @Test
    void shouldConvertSellerPageAndPreservePagination() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(13L);
        seller.getSellerInfo().setName("Seller");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("Shop");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        when(sellerDomainFacade.page(3, 7, "shop", 1))
                .thenReturn(PageResult.of(List.of(seller), 9, 3, 7));

        // Act
        PageResult<SellerResponse> result = facade.page(3, 7, "shop", 1);

        // Assert
        assertEquals(9, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(7, result.getSize());
        assertEquals(13L, result.getList().get(0).getSellerId());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(sellerDomainFacade).page(3, 7, "shop", 1);
    }
}
