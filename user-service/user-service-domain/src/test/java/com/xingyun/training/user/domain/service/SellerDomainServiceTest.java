package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：SellerDomainServiceTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerDomainServiceTest {

    @Test
    void createShouldInitSellerWithAccountRefAndDefaults() {
        // Arrange
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setAccountId(1L);
        account.getAccountInfo().setAccount("seller01");

        // Act
        Seller seller = SellerDomainService.create(account, "李四", "13800000002", "兰州优选旗舰店");

        // Assert
        assertSame(account.getAccountInfo(), seller.getAccountInfo());
        assertEquals("李四", seller.getSellerInfo().getName());
        assertEquals("13800000002", seller.getSellerInfo().getPhone());
        assertEquals("兰州优选旗舰店", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
    }

    @Test
    void assertEnabledShouldPassWhenEnabledAndThrowWhenDisabled() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        // Act / Assert
        assertDoesNotThrow(() -> SellerDomainService.assertEnabled(seller));

        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        BizException ex = assertThrows(BizException.class,
                () -> SellerDomainService.assertEnabled(seller));
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void updateProfileShouldOnlySetNonBlankValues() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setName("旧名");
        seller.getSellerInfo().setPhone("旧号");
        seller.getSellerInfo().setShopName("旧店");

        // Act
        SellerDomainService.updateProfile(seller, "新名", " ", "");

        // Assert
        assertEquals("新名", seller.getSellerInfo().getName());
        assertEquals("旧号", seller.getSellerInfo().getPhone());
        assertEquals("旧店", seller.getSellerInfo().getShopName());
    }

    @Test
    void updateProfileShouldIgnoreNullValues() {
        // Arrange
        Seller seller = new Seller();
        seller.getSellerInfo().setName("旧名");
        seller.getSellerInfo().setPhone("旧号");
        seller.getSellerInfo().setShopName("旧店");

        // Act
        SellerDomainService.updateProfile(seller, null, null, null);

        // Assert
        assertEquals("旧名", seller.getSellerInfo().getName());
        assertEquals("旧号", seller.getSellerInfo().getPhone());
        assertEquals("旧店", seller.getSellerInfo().getShopName());
    }
}
