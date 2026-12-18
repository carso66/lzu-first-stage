package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BuyerQueryFacadeImplTest {

    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final BuyerQueryFacadeImpl facade = new BuyerQueryFacadeImpl(buyerDomainFacade);

    @Test
    void shouldConvertBuyerPageAndPreservePagination() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(12L);
        buyer.getBuyerInfo().setName("Buyer");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        when(buyerDomainFacade.page(1, 10, "buyer", 1))
                .thenReturn(PageResult.of(List.of(buyer), 3, 1, 10));

        // Act
        PageResult<BuyerResponse> result = facade.page(1, 10, "buyer", 1);

        // Assert
        assertEquals(3, result.getTotal());
        assertEquals(12L, result.getList().get(0).getBuyerId());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(buyerDomainFacade).page(1, 10, "buyer", 1);
    }
}
