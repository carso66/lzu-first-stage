package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.seller.SellerDTO;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SellerConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerConverterTest {

    @Test
    void toResponseShouldMapAllFieldsAndMaskPhone() {
        // Arrange
        Seller seller = buildSeller();

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);

        // Assert
        assertEquals(1L, response.getSellerId());
        assertEquals(2L, response.getAccountId());
        assertEquals("李四", response.getName());
        assertEquals("138****0002", response.getPhone());
        assertEquals("兰州优选旗舰店", response.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals(1730000000000L, response.getCreatedAt());
    }

    @Test
    void toResponseShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(SellerConverter.INSTANCE.toResponse(null));
    }

    @Test
    void toResponseShouldHandleNullPhoneAndStatus() {
        // Arrange
        Seller seller = buildSeller();
        seller.getSellerInfo().setPhone(null);
        seller.getSellerInfo().setStatus(null);

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);

        // Assert
        assertNull(response.getPhone());
        assertNull(response.getStatus());
    }

    @Test
    void toDTOShouldMapAllFieldsAndMaskPhoneWithoutCreatedAt() {
        // Arrange
        Seller seller = buildSeller();

        // Act
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(seller);

        // Assert
        assertEquals(1L, dto.getSellerId());
        assertEquals(2L, dto.getAccountId());
        assertEquals("李四", dto.getName());
        assertEquals("138****0002", dto.getPhone());
        assertEquals("兰州优选旗舰店", dto.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), dto.getStatus());
    }

    @Test
    void toDTOShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(SellerConverter.INSTANCE.toDTO(null));
    }

    private Seller buildSeller() {
        Seller seller = new Seller();
        seller.setId(1L);
        seller.setCreatedAt(1730000000000L);
        seller.getAccountInfo().setAccountId(2L);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }
}
