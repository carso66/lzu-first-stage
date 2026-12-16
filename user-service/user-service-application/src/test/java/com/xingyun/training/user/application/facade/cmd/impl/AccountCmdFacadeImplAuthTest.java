package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.ability.sms.SmsAbility;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountCmdFacadeImplAuthTest（鉴权分支），按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class AccountCmdFacadeImplAuthTest {

    private static final long ACCOUNT_ID = 1L;

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final TokenAbilityProvider tokenAbilityProvider = mock(TokenAbilityProvider.class);
    private final SmsAbility smsAbility = mock(SmsAbility.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);

    private final AccountCmdFacadeImpl facade = new AccountCmdFacadeImpl(
            accountDomainFacade, buyerDomainFacade, sellerDomainFacade,
            passwordAbilityProvider, tokenAbilityProvider, smsAbility);

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void changePasswordShouldRejectNullRequest() {
        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.changePassword(ACCOUNT_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void changePasswordShouldRejectWhenNotLoggedIn() {
        // Arrange
        ChangePasswordRequest request = changePasswordRequest();
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.changePassword(ACCOUNT_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void changePasswordShouldRejectWhenOperatingOthersAccount() {
        // Arrange
        ChangePasswordRequest request = changePasswordRequest();
        UserContextHolder.set(new UserContext(2L, 2L, UserTypeEnum.BUYER, "李四"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.changePassword(ACCOUNT_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void changePasswordShouldDelegateWhenSelfOperation() {
        // Arrange
        ChangePasswordRequest request = changePasswordRequest();
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, UserTypeEnum.BUYER, "张三"));
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);

        // Act
        facade.changePassword(ACCOUNT_ID, request);

        // Assert
        verify(accountDomainFacade).changePassword(ACCOUNT_ID, "old", "new", passwordAbility);
    }

    @Test
    void updateStatusShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(ACCOUNT_ID, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void updateStatusShouldRejectWhenOperatingOthersAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, UserTypeEnum.BUYER, "李四"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(ACCOUNT_ID, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void updateStatusShouldRejectInvalidStatus() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, UserTypeEnum.BUYER, "张三"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(ACCOUNT_ID, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void updateStatusShouldDelegateWhenSelfOperation() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, UserTypeEnum.BUYER, "张三"));

        // Act
        facade.updateStatus(ACCOUNT_ID, UserStatusEnum.DISABLED.getCode());

        // Assert
        verify(accountDomainFacade).updateStatus(ACCOUNT_ID, UserStatusEnum.DISABLED);
    }

    private ChangePasswordRequest changePasswordRequest() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");
        return request;
    }
}
