package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.seller.SellerResponseVO;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellerEffectiveEnabledConverterTest {

    @Test
    void computesEffectiveEnabledFromSellerAndAccountState() {
        assertTrue(SellerConverter.INSTANCE.toResponse(seller()).getEffectiveEnabled());

        Seller accountDisabled = seller();
        accountDisabled.getAccountInfo().setStatus(UserStatusEnum.DISABLED);
        assertFalse(SellerConverter.INSTANCE.toResponse(accountDisabled).getEffectiveEnabled());

        Seller wrongRole = seller();
        wrongRole.getAccountInfo().setRole(UserTypeEnum.BUYER);
        assertFalse(SellerConverter.INSTANCE.toResponse(wrongRole).getEffectiveEnabled());

        Seller sellerDisabled = seller();
        sellerDisabled.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        assertFalse(SellerConverter.INSTANCE.toResponse(sellerDisabled).getEffectiveEnabled());
    }

    @Test
    void mapsEffectiveEnabledIntoResponseVO() {
        SellerResponse response = new SellerResponse();
        response.setAccountId(2L);
        response.setEffectiveEnabled(true);

        SellerResponseVO vo = SellerVOConverter.INSTANCE.toVO(response);

        assertTrue(vo.getEffectiveEnabled());
    }

    private Seller seller() {
        Seller seller = new Seller();
        seller.setId(1L);
        seller.getAccountInfo().setAccountId(2L);
        seller.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        seller.getAccountInfo().setRole(UserTypeEnum.SELLER);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }
}
