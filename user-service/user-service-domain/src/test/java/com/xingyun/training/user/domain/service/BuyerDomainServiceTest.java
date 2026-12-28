package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：BuyerDomainServiceTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class BuyerDomainServiceTest {

    /**
     * 构造一个启用且合作中的买家聚合根。
     */
    private Buyer buyer() {
        Buyer buyer = new Buyer();
        buyer.setId(1L);
        buyer.getAccountInfo().setAccountId(10L);
        buyer.getAccountInfo().setAccount("buyer01");
        buyer.getBuyerInfo().setBuyerId(1L);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
    }

    @Test
    void shouldCreateBuyerWithDefaultsAndReuseAccountInfo() {
        // Arrange
        Account account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setAccount("buyer01");

        // Act
        Buyer buyer = BuyerDomainService.create(account, "张三", "13800000001");

        // Assert
        assertSame(account.getAccountInfo(), buyer.getAccountInfo());
        assertEquals("张三", buyer.getBuyerInfo().getName());
        assertEquals("13800000001", buyer.getBuyerInfo().getPhone());
        assertEquals(UserStatusEnum.ENABLED, buyer.getBuyerInfo().getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
        assertNull(buyer.getBuyerInfo().getBuyerId());
    }

    @Test
    void shouldAllowEnabledBuyer() {
        // Arrange
        Buyer buyer = buyer();

        // Act
        Executable check = () -> BuyerDomainService.assertEnabled(buyer);

        // Assert
        assertDoesNotThrow(check);
    }

    @Test
    void shouldRejectDisabledBuyer() {
        // Arrange
        Buyer buyer = buyer();
        buyer.getBuyerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        BizException ex = assertThrows(BizException.class, () -> BuyerDomainService.assertEnabled(buyer));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldUpdateAllProvidedProfileFields() {
        // Arrange
        Buyer buyer = buyer();

        // Act
        BuyerDomainService.updateProfile(buyer, "李四", "13900000002",
                CooperationStatusEnum.TERMINATED.getCode());

        // Assert
        assertEquals("李四", buyer.getBuyerInfo().getName());
        assertEquals("13900000002", buyer.getBuyerInfo().getPhone());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
    }

    @Test
    void shouldIgnoreNullOrBlankProfileFields() {
        // Arrange
        Buyer buyer = buyer();

        // Act
        BuyerDomainService.updateProfile(buyer, "   ", null, null);
        BuyerDomainService.updateProfile(buyer, null, "   ", null);

        // Assert
        assertEquals("张三", buyer.getBuyerInfo().getName());
        assertEquals("13800000001", buyer.getBuyerInfo().getPhone());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
    }

    @Test
    void shouldUpdateOnlyProvidedProfileFields() {
        // Arrange
        Buyer buyer = buyer();

        // Act
        BuyerDomainService.updateProfile(buyer, "李四", null, null);

        // Assert
        assertEquals("李四", buyer.getBuyerInfo().getName());
        assertEquals("13800000001", buyer.getBuyerInfo().getPhone());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
    }

    @Test
    void shouldRejectInvalidCooperationStatus() {
        // Arrange
        Buyer buyer = buyer();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> BuyerDomainService.updateProfile(buyer, "李四", "13900000002", 99));

        // Assert
        assertEquals(UserServiceErrorCode.COOPERATION_STATUS_INVALID.getCode(), ex.getCode());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
    }
}
