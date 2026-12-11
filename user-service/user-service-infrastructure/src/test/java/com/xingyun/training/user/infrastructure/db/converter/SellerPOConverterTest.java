package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 验证卖家聚合和持久化对象双向映射。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
class SellerPOConverterTest {

    private final SellerPOConverter converter = SellerPOConverter.INSTANCE;

    @Test
    void roundTripPreservesIdentifiersProfileAndVersion() {
        // Arrange
        SellerPO original = new SellerPO();
        original.setId(3L);
        original.setAccountId(9L);
        original.setName("卖家");
        original.setPhone("13910000013");
        original.setShopName("店铺");
        original.setStatus(1);
        original.setCreatedAt(100L);
        original.setUpdatedAt(200L);
        original.setVersion(7);

        // Act
        Seller seller = converter.toDomain(original);
        SellerPO restored = converter.toPO(seller);

        // Assert
        assertEquals(3L, seller.getSellerInfo().getSellerId());
        assertEquals(9L, seller.getAccountInfo().getAccountId());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        assertEquals(original, restored);
    }

    @Test
    void handlesMissingSourceAndNullableFields() {
        // Arrange
        Seller noProfile = new Seller();
        noProfile.setSellerInfo(null);
        noProfile.setAccountInfo(null);

        // Act
        SellerPO empty = converter.toPO(new Seller());
        SellerPO noProfilePo = converter.toPO(noProfile);
        Seller seller = converter.toDomain(new SellerPO());

        // Assert
        assertNull(converter.toDomain(null));
        assertNull(converter.toPO(null));
        assertNull(empty.getStatus());
        assertNull(seller.getSellerInfo().getStatus());
        assertNull(noProfilePo.getAccountId());
        assertNull(noProfilePo.getName());
        assertNull(noProfilePo.getPhone());
        assertNull(noProfilePo.getShopName());
    }
}
