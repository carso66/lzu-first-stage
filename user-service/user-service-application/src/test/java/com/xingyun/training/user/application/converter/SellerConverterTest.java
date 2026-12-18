package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 对外转换必须保留卖家信息，并对手机号脱敏。 */
class SellerConverterTest {
    private Seller seller() {
        Seller seller = new Seller();
        seller.setId(1L);
        seller.getAccountInfo().setAccountId(2L);
        seller.getSellerInfo().setName("张三");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("测试店铺");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }

    @Test
    void responseMapsFieldsAndMasksPhone() {
        var response = SellerConverter.INSTANCE.toResponse(seller());
        assertEquals(1L, response.getSellerId());
        assertEquals(2L, response.getAccountId());
        assertEquals("张三", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals("测试店铺", response.getShopName());
        assertEquals(1, response.getStatus());
    }

    @Test
    void dtoMapsFieldsAndMasksPhone() {
        var dto = SellerConverter.INSTANCE.toDTO(seller());
        assertEquals(1L, dto.getSellerId());
        assertEquals(2L, dto.getAccountId());
        assertEquals("张三", dto.getName());
        assertEquals("138****0001", dto.getPhone());
        assertEquals("测试店铺", dto.getShopName());
        assertEquals(1, dto.getStatus());
    }

    @Test
    void nullInputProducesNull() {
        assertNull(SellerConverter.INSTANCE.toResponse(null));
        assertNull(SellerConverter.INSTANCE.toDTO(null));
    }

    @Test
    void missingOptionalInformationDoesNotBreakConversion() {
        Seller seller = new Seller();
        seller.setId(3L);
        seller.setAccountInfo(null);
        seller.setSellerInfo(null);
        var response = SellerConverter.INSTANCE.toResponse(seller);
        var dto = SellerConverter.INSTANCE.toDTO(seller);
        assertEquals(3L, response.getSellerId());
        assertNull(response.getAccountId());
        assertNull(response.getName());
        assertNull(response.getPhone());
        assertNull(response.getStatus());
        assertNull(dto.getPhone());
        assertNull(dto.getStatus());
    }

    @Test
    void nullStatusStaysNullAndDisabledStatusMapsToZero() {
        Seller seller = seller();
        seller.getSellerInfo().setStatus(null);
        assertNull(SellerConverter.INSTANCE.toResponse(seller).getStatus());
        assertNull(SellerConverter.INSTANCE.toDTO(seller).getStatus());
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        assertEquals(0, SellerConverter.INSTANCE.toResponse(seller).getStatus());
        assertEquals(0, SellerConverter.INSTANCE.toDTO(seller).getStatus());
    }
}
