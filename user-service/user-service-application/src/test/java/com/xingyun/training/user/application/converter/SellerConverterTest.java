package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.seller.SellerDTO;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SellerConverterTest {

    @Test
    void shouldConvertSellerToResponseAndDtoWithMaskedPhoneAndStatus() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(11L);
        AccountInfo accountInfo = new AccountInfo();
        accountInfo.setAccountId(21L);
        seller.setAccountInfo(accountInfo);
        seller.getSellerInfo().setName("seller");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("shop");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(seller);

        // Assert
        assertEquals(11L, response.getSellerId());
        assertEquals(21L, response.getAccountId());
        assertEquals("seller", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals("shop", response.getShopName());
        assertEquals(1, response.getStatus());
        assertEquals(response.getPhone(), dto.getPhone());
        assertEquals(response.getStatus(), dto.getStatus());
    }

    @Test
    void shouldHandleNullNestedFields() {
        // Arrange
        Seller seller = new Seller();
        seller.setAccountInfo(null);
        seller.setSellerInfo(null);

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(seller);

        // Assert
        assertNull(response.getAccountId());
        assertNull(response.getPhone());
        assertNull(response.getStatus());
        assertNull(dto.getAccountId());
        assertNull(dto.getPhone());
        assertNull(dto.getStatus());
    }

    @Test
    void shouldReturnNullWhenSellerIsNull() {
        // Arrange
        Seller seller = null;

        // Act
        SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);
        SellerDTO dto = SellerConverter.INSTANCE.toDTO(seller);

        // Assert
        assertNull(response);
        assertNull(dto);
    }
}
