package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SellerPOConverterTest {

    @Test
    void shouldConvertSellerPOToDomainAndBack() {
        // Arrange
        SellerPO po = new SellerPO();
        po.setId(11L);
        po.setAccountId(21L);
        po.setName("seller");
        po.setPhone("13800000001");
        po.setShopName("shop");
        po.setStatus(UserStatusEnum.DISABLED.getCode());
        po.setCreatedAt(100L);
        po.setUpdatedAt(200L);
        po.setVersion(1);

        // Act
        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);
        SellerPO converted = SellerPOConverter.INSTANCE.toPO(seller);

        // Assert
        assertEquals(11L, seller.getId());
        assertEquals(21L, seller.getAccountInfo().getAccountId());
        assertEquals("seller", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("shop", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.DISABLED, seller.getSellerInfo().getStatus());
        assertEquals(100L, seller.getCreatedAt());
        assertEquals(200L, seller.getUpdatedAt());
        assertEquals(1, seller.getVersion());
        assertEquals(po.getAccountId(), converted.getAccountId());
        assertEquals(po.getName(), converted.getName());
        assertEquals(po.getPhone(), converted.getPhone());
        assertEquals(po.getShopName(), converted.getShopName());
        assertEquals(po.getStatus(), converted.getStatus());
    }

    @Test
    void shouldReturnNullForNullInputs() {
        // Arrange
        SellerPO po = null;
        Seller seller = null;

        // Act
        Seller domain = SellerPOConverter.INSTANCE.toDomain(po);
        SellerPO converted = SellerPOConverter.INSTANCE.toPO(seller);

        // Assert
        assertNull(domain);
        assertNull(converted);
    }

    @Test
    void shouldConvertNullStatusWithoutFailing() {
        // Arrange
        SellerPO po = new SellerPO();
        po.setId(12L);
        po.setAccountId(22L);

        // Act
        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);
        AccountInfo accountInfo = seller.getAccountInfo();

        // Assert
        assertEquals(22L, accountInfo.getAccountId());
        assertNull(seller.getSellerInfo().getStatus());
    }
}
