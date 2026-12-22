package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.request.account.ChangePasswordRequestVO;
import com.xingyun.training.user.application.domain.request.account.CreateAccountRequestVO;
import com.xingyun.training.user.application.domain.request.account.LoginRequestVO;
import com.xingyun.training.user.application.domain.request.account.SmsCodeRequestVO;
import com.xingyun.training.user.application.domain.request.account.UpdateStatusRequestVO;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
import com.xingyun.training.user.client.domain.request.account.CreateAccountRequest;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.request.account.SmsCodeRequest;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：AccountRequestConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class AccountRequestConverterTest {

    @Test
    void shouldMapLoginVoToRequest() {
        // Arrange
        LoginRequestVO vo = new LoginRequestVO();
        vo.setAccount("buyer01");
        vo.setPassword("123456");

        // Act
        LoginRequest request = AccountRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("buyer01", request.getAccount());
        assertEquals("123456", request.getPassword());
    }

    @Test
    void shouldMapCreateAccountVoToRequest() {
        // Arrange
        CreateAccountRequestVO vo = new CreateAccountRequestVO();
        vo.setAccount("seller01");
        vo.setPassword("123456");
        vo.setName("李四");
        vo.setPhone("13900000002");
        vo.setRole("SELLER");

        // Act
        CreateAccountRequest request = AccountRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("seller01", request.getAccount());
        assertEquals("123456", request.getPassword());
        assertEquals("李四", request.getName());
        assertEquals("13900000002", request.getPhone());
        assertEquals("SELLER", request.getRole());
    }

    @Test
    void shouldMapChangePasswordVoToRequest() {
        // Arrange
        ChangePasswordRequestVO vo = new ChangePasswordRequestVO();
        vo.setOldPassword("123456");
        vo.setNewPassword("654321");

        // Act
        ChangePasswordRequest request = AccountRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("123456", request.getOldPassword());
        assertEquals("654321", request.getNewPassword());
    }

    @Test
    void shouldMapUpdateStatusVoToRequest() {
        // Arrange
        UpdateStatusRequestVO vo = new UpdateStatusRequestVO();
        vo.setStatus(0);

        // Act
        UpdateStatusRequest request = AccountRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals(0, request.getStatus());
    }

    @Test
    void shouldMapSmsCodeVoToRequest() {
        // Arrange
        SmsCodeRequestVO vo = new SmsCodeRequestVO();
        vo.setPhone("13800000001");

        // Act
        SmsCodeRequest request = AccountRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("13800000001", request.getPhone());
    }

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        LoginRequestVO loginVo = null;
        CreateAccountRequestVO createVo = null;
        ChangePasswordRequestVO changePasswordVo = null;
        UpdateStatusRequestVO updateStatusVo = null;
        SmsCodeRequestVO smsCodeVo = null;

        // Act
        LoginRequest loginRequest = AccountRequestConverter.INSTANCE.toRequest(loginVo);
        CreateAccountRequest createRequest = AccountRequestConverter.INSTANCE.toRequest(createVo);
        ChangePasswordRequest changePasswordRequest = AccountRequestConverter.INSTANCE.toRequest(changePasswordVo);
        UpdateStatusRequest updateStatusRequest = AccountRequestConverter.INSTANCE.toRequest(updateStatusVo);
        SmsCodeRequest smsCodeRequest = AccountRequestConverter.INSTANCE.toRequest(smsCodeVo);

        // Assert
        assertNull(loginRequest);
        assertNull(createRequest);
        assertNull(changePasswordRequest);
        assertNull(updateStatusRequest);
        assertNull(smsCodeRequest);
    }
}
