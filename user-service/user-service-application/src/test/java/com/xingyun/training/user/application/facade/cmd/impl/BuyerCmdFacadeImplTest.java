package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * <p> @description 单元测试：BuyerCmdFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-14
 **/
class BuyerCmdFacadeImplTest {

    private static final long BUYER_ID = 10L;

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final BuyerCmdFacadeImpl facade = new BuyerCmdFacadeImpl(
            accountDomainFacade, buyerDomainFacade, passwordAbilityProvider);

    @Test
    void shouldUpdateBuyerStatusWhenStatusCodeIsValid() {
        // Arrange
        Integer disabledStatus = UserStatusEnum.DISABLED.getCode();

        // Act
        facade.updateStatus(BUYER_ID, disabledStatus);

        // Assert
        verify(buyerDomainFacade).updateStatus(BUYER_ID, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldRejectNullBuyerStatus() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(BUYER_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void shouldRejectInvalidBuyerStatus() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(BUYER_ID, -1));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(buyerDomainFacade);
    }
}
