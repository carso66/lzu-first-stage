package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 卖家持久化对象与聚合之间的字段和状态转换。 */
class SellerPOConverterTest {

    @Test
    void mapsIdentifiersAndProfileInBothDirections() {
        SellerPO stored = new SellerPO();
        stored.setId(4L);
        stored.setAccountId(7L);
        stored.setName("seller");
        stored.setPhone("13800000003");
        stored.setShopName("shop");
        stored.setStatus(0);
        stored.setCreatedAt(10L);
        stored.setUpdatedAt(11L);
        stored.setVersion(0);

        var seller = SellerPOConverter.INSTANCE.toDomain(stored);
        var converted = SellerPOConverter.INSTANCE.toPO(seller);

        assertEquals(4L, seller.getId());
        assertEquals(4L, seller.getSellerInfo().getSellerId());
        assertEquals(7L, seller.getAccountInfo().getAccountId());
        assertEquals(UserStatusEnum.DISABLED, seller.getSellerInfo().getStatus());
        assertEquals(stored, converted);
    }

    @Test
    void handlesNullObjectsAndStatus() {
        var converter = SellerPOConverter.INSTANCE;
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
        assertNull(converter.fromStatus(null));
        assertNull(converter.toStatus(null));

        Seller seller = new Seller();
        seller.setAccountInfo(null);
        seller.setSellerInfo(null);
        var po = converter.toPO(seller);

        assertNull(po.getAccountId());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getShopName());
        assertNull(po.getStatus());
    }
}
