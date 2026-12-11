package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.request.seller.RegisterSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerStatusRequestVO;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 卖家实例转换、字段映射及脱敏。 */
class SellerConverterTest {

    @Test
    void mapsResponseDtoAndVo() {
        Seller seller = new Seller();
        seller.setId(11L);
        seller.getAccountInfo().setAccountId(21L);
        seller.getSellerInfo().setName(" seller-name ");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("seller-shop");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        var response = SellerConverter.INSTANCE.toResponse(seller);
        var dto = SellerConverter.INSTANCE.toDTO(seller);
        var vo = SellerVOConverter.INSTANCE.toVO(response);

        assertEquals(11L, response.getSellerId());
        assertEquals(21L, response.getAccountId());
        assertEquals(" seller-name ", response.getName());
        assertEquals("seller-shop", response.getShopName());
        assertEquals(1, response.getStatus());
        assertEquals("138****0002", response.getPhone());
        assertEquals(response.getPhone(), dto.getPhone());
        assertEquals(response.getStatus(), dto.getStatus());
        assertEquals(response.getPhone(), vo.getPhone());
        assertEquals(response.getShopName(), vo.getShopName());
        assertEquals(response.getSellerId(), vo.getSellerId());
    }

    @Test
    void handlesMissingFieldsAndMasksShortHistoricalNumbers() {
        Seller seller = new Seller();
        seller.getSellerInfo().setPhone("1234567");

        assertEquals("****", SellerConverter.INSTANCE.toResponse(seller).getPhone());
        assertNull(SellerConverter.INSTANCE.toResponse(seller).getStatus());
        assertNull(SellerConverter.INSTANCE.toDTO(seller).getStatus());

        seller.setSellerInfo(null);
        seller.setAccountInfo(null);
        assertNull(SellerConverter.INSTANCE.toResponse(seller).getPhone());
        assertNull(SellerConverter.INSTANCE.toDTO(seller).getAccountId());
        assertNull(SellerConverter.INSTANCE.toResponse(null));
        assertNull(SellerConverter.INSTANCE.toDTO(null));
        assertNull(SellerVOConverter.INSTANCE.toVO(null));
    }

    @Test
    void mapsRequestVoFields() {
        var register = new RegisterSellerRequestVO();
        register.setAccount("seller");
        register.setPassword("password");
        register.setName("seller-name");
        register.setPhone("13800000002");
        register.setShopName("seller-shop");
        var update = new UpdateSellerRequestVO();
        update.setName("new-name");
        update.setPhone("13800000003");
        update.setShopName("new-shop");
        var status = new UpdateSellerStatusRequestVO();
        status.setStatus(0);

        var request = SellerRequestConverter.INSTANCE.toRequest(register);
        assertEquals(register.getAccount(), request.getAccount());
        assertEquals(register.getPassword(), request.getPassword());
        assertEquals(register.getPhone(), request.getPhone());
        assertEquals(register.getName(), request.getName());
        assertEquals(register.getShopName(), request.getShopName());
        var updateRequest = SellerRequestConverter.INSTANCE.toRequest(update);
        assertEquals(update.getName(), updateRequest.getName());
        assertEquals(update.getPhone(), updateRequest.getPhone());
        assertEquals(update.getShopName(), updateRequest.getShopName());
        assertEquals(0, SellerRequestConverter.INSTANCE.toRequest(status).getStatus());
        assertNull(SellerRequestConverter.INSTANCE.toRequest((RegisterSellerRequestVO) null));
        assertNull(SellerRequestConverter.INSTANCE.toRequest((UpdateSellerRequestVO) null));
        assertNull(SellerRequestConverter.INSTANCE.toRequest((UpdateSellerStatusRequestVO) null));
    }
}
