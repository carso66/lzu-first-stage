package com.xingyun.training.user.application.facade.impl.account;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.cmd.AccountCmdFacade;
import com.xingyun.training.user.application.facade.query.AccountQueryFacade;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
import com.xingyun.training.user.client.domain.request.account.CreateAccountRequest;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.request.account.SmsCodeRequest;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
import com.xingyun.training.user.client.domain.response.account.SmsCodeResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class AccountFacadeImplTest {

    private final AccountCmdFacade accountCmdFacade = mock(AccountCmdFacade.class);
    private final AccountQueryFacade accountQueryFacade = mock(AccountQueryFacade.class);
    private final AccountFacadeImpl facade = new AccountFacadeImpl(accountCmdFacade, accountQueryFacade);

    @AfterEach
    void clearUserContext() {
        UserContextHolder.clear();
    }

    @Test
    void shouldWrapCreateResponse() {
        // Arrange
        CreateAccountRequest request = new CreateAccountRequest();
        AccountResponse data = new AccountResponse();
        data.setAccountId(1L);
        when(accountCmdFacade.create(request)).thenReturn(data);

        // Act
        ApiResponse<AccountResponse> response = facade.create(request);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(accountCmdFacade).create(request);
    }

    @Test
    void shouldWrapLoginResponse() {
        // Arrange
        LoginRequest request = new LoginRequest();
        LoginResponse data = new LoginResponse();
        data.setToken("jwt-token");
        when(accountCmdFacade.login(request)).thenReturn(data);

        // Act
        ApiResponse<LoginResponse> response = facade.login(request);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(accountCmdFacade).login(request);
    }

    @Test
    void shouldWrapDetailResponse() {
        // Arrange
        AccountResponse data = new AccountResponse();
        data.setAccountId(1L);
        when(accountQueryFacade.detail(1L)).thenReturn(data);

        // Act
        ApiResponse<AccountResponse> response = facade.detail(1L);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(accountQueryFacade).detail(1L);
    }

    @Test
    void shouldWrapPageResponse() {
        // Arrange
        PageResult<AccountResponse> data = PageResult.of(List.of(), 0L, 1, 10);
        when(accountQueryFacade.page(1, 10, "buyer", 1)).thenReturn(data);

        // Act
        ApiResponse<PageResult<AccountResponse>> response = facade.page(1, 10, "buyer", 1);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(accountQueryFacade).page(1, 10, "buyer", 1);
    }

    @Test
    void shouldWrapSmsCodeResponse() {
        // Arrange
        SmsCodeRequest request = new SmsCodeRequest();
        request.setPhone("13800000001");
        SmsCodeResponse data = new SmsCodeResponse();
        data.setCode("123456");
        when(accountCmdFacade.sendSmsCode(request)).thenReturn(data);

        // Act
        ApiResponse<SmsCodeResponse> response = facade.sendSmsCode(request);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(accountCmdFacade).sendSmsCode(request);
    }

    @Test
    void shouldRejectUpdateStatusWithoutUserContext() {
        // Arrange
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(0);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(1L, request));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(accountCmdFacade, accountQueryFacade);
    }

    @Test
    void shouldRejectUpdateStatusForOtherAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(0);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(2L, request));

        // Assert
        assertEquals(UserServiceErrorCode.ONLY_OPERATE_SELF_ACCOUNT.getCode(), ex.getCode());
        verifyNoInteractions(accountCmdFacade, accountQueryFacade);
    }

    @Test
    void shouldUpdateStatusForSelfAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(0);

        // Act
        ApiResponse<Void> response = facade.updateStatus(1L, request);

        // Assert
        assertEquals(0, response.getCode());
        assertNull(response.getData());
        verify(accountCmdFacade).updateStatus(1L, 0);
        verifyNoInteractions(accountQueryFacade);
    }

    @Test
    void shouldRejectChangePasswordWithoutUserContext() {
        // Arrange
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("654321");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.changePassword(1L, request));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(accountCmdFacade, accountQueryFacade);
    }

    @Test
    void shouldRejectChangePasswordForOtherAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("654321");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.changePassword(2L, request));

        // Assert
        assertEquals(UserServiceErrorCode.ONLY_MODIFY_SELF_PASSWORD.getCode(), ex.getCode());
        verifyNoInteractions(accountCmdFacade, accountQueryFacade);
    }

    @Test
    void shouldChangePasswordForSelfAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("654321");

        // Act
        ApiResponse<Void> response = facade.changePassword(1L, request);

        // Assert
        assertEquals(0, response.getCode());
        assertNull(response.getData());
        verify(accountCmdFacade).changePassword(1L, request);
        verifyNoInteractions(accountQueryFacade);
    }
}
