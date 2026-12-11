package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证卖家创建、资料局部修改和禁用规则。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
class SellerDomainServiceTest {

    @Test
    void createsAnEnabledSellerWithTheSuppliedAccountAndProfile() {
        // Arrange
        Account account = new Account();
        account.getAccountInfo().setAccountId(9L);

        // Act
        Seller seller = SellerDomainService.create(account, "卖家", "13910000012", "原店铺");

        // Assert
        assertSame(account.getAccountInfo(), seller.getAccountInfo());
        assertEquals("卖家", seller.getSellerInfo().getName());
        assertEquals("13910000012", seller.getSellerInfo().getPhone());
        assertEquals("原店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
    }

    @Test
    void updatesSuppliedProfileFieldsAndKeepsBlankOrOmittedFields() {
        // Arrange
        Seller seller = SellerDomainService.create(new Account(), "卖家", "13910000012", "原店铺");

        // Act
        SellerDomainService.updateProfile(seller, " ", null, "新店铺");

        // Assert
        assertEquals("卖家", seller.getSellerInfo().getName());
        assertEquals("13910000012", seller.getSellerInfo().getPhone());
        assertEquals("新店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
    }

    @Test
    void rejectsDisabledSeller() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        BizException error = assertThrows(BizException.class, () -> SellerDomainService.assertEnabled(seller));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), error.getCode());
    }
}
