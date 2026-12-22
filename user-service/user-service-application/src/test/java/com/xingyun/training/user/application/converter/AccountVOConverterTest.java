package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.account.AccountResponseVO;
import com.xingyun.training.user.application.domain.response.account.LoginResponseVO;
import com.xingyun.training.user.application.domain.response.account.SmsCodeResponseVO;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
import com.xingyun.training.user.client.domain.response.account.SmsCodeResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：AccountVOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class AccountVOConverterTest {

    @Test
    void shouldMapAccountResponseToVo() {
        // Arrange
        AccountResponse response = new AccountResponse();
        response.setAccountId(1L);
        response.setAccount("buyer01");
        response.setName("张三");
        response.setPhone("138****0001");
        response.setStatus(1);
        response.setRole("BUYER");

        // Act
        AccountResponseVO vo = AccountVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals(1L, vo.getAccountId());
        assertEquals("buyer01", vo.getAccount());
        assertEquals("张三", vo.getName());
        assertEquals("138****0001", vo.getPhone());
        assertEquals(1, vo.getStatus());
        assertEquals("BUYER", vo.getRole());
    }

    @Test
    void shouldMapLoginResponseToVo() {
        // Arrange
        LoginResponse response = new LoginResponse();
        response.setToken("jwt-token");
        response.setAccountId(1L);
        response.setUserId(1L);
        response.setRole("BUYER");
        response.setName("张三");

        // Act
        LoginResponseVO vo = AccountVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals("jwt-token", vo.getToken());
        assertEquals(1L, vo.getAccountId());
        assertEquals(1L, vo.getUserId());
        assertEquals("BUYER", vo.getRole());
        assertEquals("张三", vo.getName());
    }

    @Test
    void shouldMapSmsCodeResponseToVo() {
        // Arrange
        SmsCodeResponse response = new SmsCodeResponse();
        response.setCode("123456");

        // Act
        SmsCodeResponseVO vo = AccountVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals("123456", vo.getCode());
    }

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        AccountResponse accountResponse = null;
        LoginResponse loginResponse = null;
        SmsCodeResponse smsCodeResponse = null;

        // Act
        AccountResponseVO accountVo = AccountVOConverter.INSTANCE.toVO(accountResponse);
        LoginResponseVO loginVo = AccountVOConverter.INSTANCE.toVO(loginResponse);
        SmsCodeResponseVO smsCodeVo = AccountVOConverter.INSTANCE.toVO(smsCodeResponse);

        // Assert
        assertNull(accountVo);
        assertNull(loginVo);
        assertNull(smsCodeVo);
    }
}
