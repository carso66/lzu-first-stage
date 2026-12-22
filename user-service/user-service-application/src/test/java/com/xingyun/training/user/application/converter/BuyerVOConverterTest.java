package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.buyer.BuyerResponseVO;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：BuyerVOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class BuyerVOConverterTest {

    @Test
    void shouldMapBuyerResponseToVo() {
        // Arrange
        BuyerResponse response = new BuyerResponse();
        response.setBuyerId(1L);
        response.setAccountId(2L);
        response.setName("张三");
        response.setPhone("138****0001");
        response.setStatus(1);
        response.setCooperationStatus(1);

        // Act
        BuyerResponseVO vo = BuyerVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals(1L, vo.getBuyerId());
        assertEquals(2L, vo.getAccountId());
        assertEquals("张三", vo.getName());
        assertEquals("138****0001", vo.getPhone());
        assertEquals(1, vo.getStatus());
        assertEquals(1, vo.getCooperationStatus());
    }

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        BuyerResponse response = null;

        // Act
        BuyerResponseVO vo = BuyerVOConverter.INSTANCE.toVO(response);

        // Assert
        assertNull(vo);
    }
}
