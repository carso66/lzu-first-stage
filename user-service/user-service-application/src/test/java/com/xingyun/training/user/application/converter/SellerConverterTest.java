package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.seller.SellerDTO;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 验证卖家响应与 DTO 的字段映射和脱敏。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
class SellerConverterTest {

    @Test
    void mapsSellerProfileWithMaskedPhoneToResponseAndDto() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(3L);
        seller.getAccountInfo().setAccountId(9L);
        seller.getSellerInfo().setName("卖家");
        seller.getSellerInfo().setPhone("13910000011");
        seller.getSellerInfo().setShopName("店铺");
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(seller);

        // Assert
        assertEquals(3L, response.getSellerId());
        assertEquals(9L, response.getAccountId());
        assertEquals("卖家", response.getName());
        assertEquals("139****0011", response.getPhone());
        assertEquals("店铺", response.getShopName());
        assertEquals(0, response.getStatus());
        assertEquals(3L, dto.getSellerId());
        assertEquals(9L, dto.getAccountId());
        assertEquals("卖家", dto.getName());
        assertEquals("139****0011", dto.getPhone());
        assertEquals("店铺", dto.getShopName());
        assertEquals(0, dto.getStatus());
    }

    @Test
    void handlesMissingProfilesAndStatus() {
        // Arrange
        Seller empty = new Seller();
        Seller noProfile = new Seller();
        noProfile.setAccountInfo(null);
        noProfile.setSellerInfo(null);

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(empty);
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(empty);
        SellerResponse noProfileResponse = SellerConverter.INSTANCE.toResponse(noProfile);
        SellerDTO noProfileDto = SellerConverter.INSTANCE.toDTO(noProfile);

        // Assert
        assertNull(SellerConverter.INSTANCE.toResponse(null));
        assertNull(SellerConverter.INSTANCE.toDTO(null));
        assertNull(response.getStatus());
        assertNull(dto.getStatus());
        assertNull(noProfileResponse.getPhone());
        assertNull(noProfileDto.getPhone());
        assertNull(noProfileResponse.getAccountId());
        assertNull(noProfileDto.getAccountId());
    }
}
