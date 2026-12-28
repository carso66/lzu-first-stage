package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.request.buyer.RegisterBuyerRequestVO;
import com.xingyun.training.user.application.domain.request.buyer.UpdateBuyerRequestVO;
import com.xingyun.training.user.application.domain.request.buyer.UpdateBuyerStatusRequestVO;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：BuyerRequestConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class BuyerRequestConverterTest {

    @Test
    void shouldMapRegisterBuyerVoToRequest() {
        // Arrange
        RegisterBuyerRequestVO vo = new RegisterBuyerRequestVO();
        vo.setAccount("buyer01");
        vo.setPassword("123456");
        vo.setName("张三");
        vo.setPhone("13800000001");

        // Act
        RegisterBuyerRequest request = BuyerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("buyer01", request.getAccount());
        assertEquals("123456", request.getPassword());
        assertEquals("张三", request.getName());
        assertEquals("13800000001", request.getPhone());
    }

    @Test
    void shouldMapUpdateBuyerVoToRequest() {
        // Arrange
        UpdateBuyerRequestVO vo = new UpdateBuyerRequestVO();
        vo.setName("李四");
        vo.setPhone("13900000002");
        vo.setCooperationStatus(2);

        // Act
        UpdateBuyerRequest request = BuyerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("李四", request.getName());
        assertEquals("13900000002", request.getPhone());
        assertEquals(2, request.getCooperationStatus());
    }

    @Test
    void shouldMapUpdateBuyerStatusVoToRequest() {
        // Arrange
        UpdateBuyerStatusRequestVO vo = new UpdateBuyerStatusRequestVO();
        vo.setStatus(0);

        // Act
        UpdateStatusRequest request = BuyerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals(0, request.getStatus());
    }

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        RegisterBuyerRequestVO registerVo = null;
        UpdateBuyerRequestVO updateVo = null;
        UpdateBuyerStatusRequestVO statusVo = null;

        // Act
        RegisterBuyerRequest registerRequest = BuyerRequestConverter.INSTANCE.toRequest(registerVo);
        UpdateBuyerRequest updateRequest = BuyerRequestConverter.INSTANCE.toRequest(updateVo);
        UpdateStatusRequest statusRequest = BuyerRequestConverter.INSTANCE.toRequest(statusVo);

        // Assert
        assertNull(registerRequest);
        assertNull(updateRequest);
        assertNull(statusRequest);
    }
}
