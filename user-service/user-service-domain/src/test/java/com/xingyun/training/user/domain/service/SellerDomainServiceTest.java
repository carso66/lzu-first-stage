package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests Seller domain creation and status rules. */
class SellerDomainServiceTest {

    @Test
    void shouldCreateEnabledSellerAndReuseAccountInfo() {
        // Arrange
        Account account = new Account();
        account.setId(21L);
        account.getAccountInfo().setAccountId(21L);

        // Act
        Seller seller = SellerDomainService.create(account, "卖家姓名", "13800000001", "示例店铺");

        // Assert
        assertEquals(account.getAccountInfo(), seller.getAccountInfo());
        assertEquals(21L, seller.getAccountInfo().getAccountId());
        assertEquals("卖家姓名", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("示例店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
    }

    @Test
    void shouldUpdateOnlyNonblankProfileFields() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setName("旧姓名");
        seller.getSellerInfo().setPhone("13800000000");
        seller.getSellerInfo().setShopName("旧店铺");

        // Act
        SellerDomainService.updateProfile(seller, "新姓名", "  ", null);

        // Assert
        assertEquals("新姓名", seller.getSellerInfo().getName());
        assertEquals("13800000000", seller.getSellerInfo().getPhone());
        assertEquals("旧店铺", seller.getSellerInfo().getShopName());
    }

    @Test
    void shouldRejectDisabledSellerForEnabledOnlyOperations() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        BizException exception = assertThrows(BizException.class, () -> SellerDomainService.assertEnabled(seller));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), exception.getCode());
    }
}
