package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SellerDomainServiceTest {

    @Test
    void shouldCreateEnabledSellerAndReuseAccountInfo() {
        // Arrange
        Account account = new Account();
        AccountInfo accountInfo = account.getAccountInfo();
        accountInfo.setAccountId(21L);

        // Act
        Seller seller = SellerDomainService.create(account, "seller", "13800000001", "shop");

        // Assert
        assertSame(accountInfo, seller.getAccountInfo());
        assertEquals("seller", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("shop", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
    }

    @Test
    void shouldRejectDisabledSeller() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        BizException ex = assertThrows(BizException.class, () -> SellerDomainService.assertEnabled(seller));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldUpdateOnlyNonBlankProfileFields() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setName("old-name");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("old-shop");

        // Act
        SellerDomainService.updateProfile(seller, "new-name", " ", null);

        // Assert
        assertEquals("new-name", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("old-shop", seller.getSellerInfo().getShopName());
    }
}
