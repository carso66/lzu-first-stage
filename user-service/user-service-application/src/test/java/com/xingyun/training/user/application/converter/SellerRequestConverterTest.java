package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.request.seller.RegisterSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerStatusRequestVO;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SellerRequestConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
class SellerRequestConverterTest {

    @Test
    void toRegisterRequestShouldMapAllFields() {
        // Arrange
        RegisterSellerRequestVO vo = new RegisterSellerRequestVO();
        vo.setAccount("seller01");
        vo.setPassword("123456");
        vo.setName("李四");
        vo.setPhone("13800000002");
        vo.setShopName("兰州优选旗舰店");

        // Act
        RegisterSellerRequest request = SellerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("seller01", request.getAccount());
        assertEquals("123456", request.getPassword());
        assertEquals("李四", request.getName());
        assertEquals("13800000002", request.getPhone());
        assertEquals("兰州优选旗舰店", request.getShopName());
    }

    @Test
    void toRegisterRequestShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(SellerRequestConverter.INSTANCE.toRequest((RegisterSellerRequestVO) null));
    }

    @Test
    void toUpdateRequestShouldMapAllFields() {
        // Arrange
        UpdateSellerRequestVO vo = new UpdateSellerRequestVO();
        vo.setName("李四（新）");
        vo.setPhone("13800000022");
        vo.setShopName("兰州精选旗舰店");

        // Act
        UpdateSellerRequest request = SellerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("李四（新）", request.getName());
        assertEquals("13800000022", request.getPhone());
        assertEquals("兰州精选旗舰店", request.getShopName());
    }

    @Test
    void toUpdateStatusRequestShouldMapStatus() {
        // Arrange
        UpdateSellerStatusRequestVO vo = new UpdateSellerStatusRequestVO();
        vo.setStatus(1);

        // Act
        UpdateStatusRequest request = SellerRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals(1, request.getStatus());
    }

    @Test
    void toUpdateStatusRequestShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(SellerRequestConverter.INSTANCE.toRequest((UpdateSellerStatusRequestVO) null));
    }
}
