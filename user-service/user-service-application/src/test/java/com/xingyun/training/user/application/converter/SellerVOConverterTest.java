package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.seller.SellerResponseVO;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SellerVOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
class SellerVOConverterTest {

    @Test
    void toVOShouldMapAllFields() {
        // Arrange
        SellerResponse response = new SellerResponse();
        response.setSellerId(1L);
        response.setAccountId(2L);
        response.setName("李四");
        response.setPhone("138****0002");
        response.setShopName("兰州优选旗舰店");
        response.setStatus(1);
        response.setCreatedAt(1730000000000L);

        // Act
        SellerResponseVO vo = SellerVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals(1L, vo.getSellerId());
        assertEquals(2L, vo.getAccountId());
        assertEquals("李四", vo.getName());
        assertEquals("138****0002", vo.getPhone());
        assertEquals("兰州优选旗舰店", vo.getShopName());
        assertEquals(1, vo.getStatus());
        assertEquals(1730000000000L, vo.getCreatedAt());
    }

    @Test
    void toVOShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(SellerVOConverter.INSTANCE.toVO(null));
    }
}
