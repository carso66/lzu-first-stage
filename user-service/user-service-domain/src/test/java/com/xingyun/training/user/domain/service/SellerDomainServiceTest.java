package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 卖家建档、手机号规则和局部修改。 */
class SellerDomainServiceTest {

    @Test
    void createsEnabledProfileAndKeepsUnchangedFields() {
        Account account = new Account();
        account.getAccountInfo().setAccountId(7L);
        var seller = SellerDomainService.create(account, "name", "13800000001", "old-shop");

        SellerDomainService.updateProfile(seller, null, null, "new-shop");

        assertSame(account.getAccountInfo(), seller.getAccountInfo());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        assertEquals("name", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("new-shop", seller.getSellerInfo().getShopName());
        assertDoesNotThrow(() -> SellerDomainService.assertEnabled(seller));

        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        var error = assertThrows(BizException.class, () -> SellerDomainService.assertEnabled(seller));
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), error.getCode());
    }

    @Test
    void normalizesPhoneAndRejectsInvalidInput() {
        assertEquals("13800000001", SellerDomainService.normalizePhone(" 13800000001 "));
        var error = assertThrows(BizException.class, () -> SellerDomainService.normalizePhone("123abc"));
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertThrows(BizException.class, () -> SellerDomainService.normalizePhone(null));
    }
}
