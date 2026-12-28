package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SellerQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class SellerQueryFacadeImplTest {

    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final SellerQueryFacadeImpl facade = new SellerQueryFacadeImpl(sellerDomainFacade);

    @Test
    void shouldMapSellerDetailToResponseWithMaskedPhone() {
        // Arrange
        Seller seller = buildSeller(1L, 11L, "李四", "13800000002",
                "兰州优选旗舰店", UserStatusEnum.ENABLED);
        when(sellerDomainFacade.getById(1L)).thenReturn(seller);

        // Act
        SellerResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getSellerId());
        assertEquals(11L, response.getAccountId());
        assertEquals("李四", response.getName());
        assertEquals("138****0002", response.getPhone());
        assertEquals("兰州优选旗舰店", response.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        verify(sellerDomainFacade).getById(1L);
    }

    @Test
    void shouldPropagateSellerNotFoundWhenDetailMissing() {
        // Arrange
        when(sellerDomainFacade.getById(99L))
                .thenThrow(new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(99L));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerDomainFacade).getById(99L);
    }

    @Test
    void shouldMapSellerPageToResponsesAndPreservePagingMetadata() {
        // Arrange
        Seller seller = buildSeller(1L, 11L, "李四", "13800000002",
                "兰州优选旗舰店", UserStatusEnum.ENABLED);
        Seller another = buildSeller(2L, 22L, "王五", "13900000003",
                "兰州优选二店", UserStatusEnum.DISABLED);
        when(sellerDomainFacade.page(1, 10, "兰州", 1))
                .thenReturn(PageResult.of(List.of(seller, another), 2L, 1, 10));

        // Act
        PageResult<SellerResponse> result = facade.page(1, 10, "兰州", 1);

        // Assert
        verify(sellerDomainFacade).page(1, 10, "兰州", 1);
        assertEquals(2L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(2, result.getList().size());

        SellerResponse first = result.getList().get(0);
        assertEquals(1L, first.getSellerId());
        assertEquals(11L, first.getAccountId());
        assertEquals("李四", first.getName());
        assertEquals("138****0002", first.getPhone());
        assertEquals("兰州优选旗舰店", first.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), first.getStatus());

        SellerResponse second = result.getList().get(1);
        assertEquals(2L, second.getSellerId());
        assertEquals(22L, second.getAccountId());
        assertEquals("王五", second.getName());
        assertEquals("139****0003", second.getPhone());
        assertEquals("兰州优选二店", second.getShopName());
        assertEquals(UserStatusEnum.DISABLED.getCode(), second.getStatus());
    }

    @Test
    void shouldReturnEmptyPageWhenDomainFacadeHasNoSellers() {
        // Arrange
        when(sellerDomainFacade.page(2, 20, null, null))
                .thenReturn(PageResult.of(List.of(), 0L, 2, 20));

        // Act
        PageResult<SellerResponse> result = facade.page(2, 20, null, null);

        // Assert
        verify(sellerDomainFacade).page(2, 20, null, null);
        assertEquals(0L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
        assertTrue(result.getList().isEmpty());
    }

    /**
     * 构造测试用的卖家聚合根。
     */
    private Seller buildSeller(Long id, Long accountId, String name, String phone,
                               String shopName, UserStatusEnum status) {
        Seller entity = new Seller();
        entity.setId(id);
        entity.getAccountInfo().setAccountId(accountId);
        entity.getSellerInfo().setName(name);
        entity.getSellerInfo().setPhone(phone);
        entity.getSellerInfo().setShopName(shopName);
        entity.getSellerInfo().setStatus(status);
        return entity;
    }
}
