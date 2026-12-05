package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests Seller domain and persistence object conversions. */
class SellerPOConverterTest {

    @Test
    void shouldConvertSellerPOToDomainIncludingSellerAndAccountFields() {
        // Arrange
        SellerPO po = new SellerPO();
        po.setId(11L);
        po.setAccountId(101L);
        po.setName("卖家姓名");
        po.setPhone("13800000001");
        po.setShopName("示例店铺");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000001000L);
        po.setVersion(2);

        // Act
        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(11L, seller.getId());
        assertEquals(11L, seller.getSellerInfo().getSellerId());
        assertEquals(101L, seller.getAccountInfo().getAccountId());
        assertEquals("卖家姓名", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("示例店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        assertEquals(1700000000000L, seller.getCreatedAt());
        assertEquals(1700000001000L, seller.getUpdatedAt());
        assertEquals(2, seller.getVersion());
    }

    @Test
    void shouldConvertSellerDomainToPOAndHandleNullInput() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(12L);
        seller.getAccountInfo().setAccountId(102L);
        seller.getSellerInfo().setName("另一卖家");
        seller.getSellerInfo().setPhone("13900000002");
        seller.getSellerInfo().setShopName("新店铺");
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        SellerPO po = SellerPOConverter.INSTANCE.toPO(seller);

        // Assert
        assertEquals(12L, po.getId());
        assertEquals(102L, po.getAccountId());
        assertEquals("另一卖家", po.getName());
        assertEquals("13900000002", po.getPhone());
        assertEquals("新店铺", po.getShopName());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertNull(SellerPOConverter.INSTANCE.toPO(null));
        assertNull(SellerPOConverter.INSTANCE.toDomain(null));
    }
}
