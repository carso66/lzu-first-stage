package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SellerPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerPOConverterTest {

    private static final long SELLER_ID = 1001L;
    private static final long ACCOUNT_ID = 2002L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        SellerPO nullPo = null;
        Seller nullDomain = null;

        // Act
        Seller domainResult = SellerPOConverter.INSTANCE.toDomain(nullPo);
        SellerPO poResult = SellerPOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        // Arrange
        SellerPO po = new SellerPO();
        po.setId(SELLER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("李四");
        po.setPhone("13800000002");
        po.setShopName("兰州优选旗舰店");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        // Act
        Seller domain = SellerPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(domain);
        assertEquals(SELLER_ID, domain.getId());
        assertEquals(SELLER_ID, domain.getSellerInfo().getSellerId());
        assertEquals(ACCOUNT_ID, domain.getAccountInfo().getAccountId());
        assertEquals("李四", domain.getSellerInfo().getName());
        assertEquals("13800000002", domain.getSellerInfo().getPhone());
        assertEquals("兰州优选旗舰店", domain.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, domain.getSellerInfo().getStatus());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
    }

    @Test
    void shouldHandleNullNestedFieldsWhenConvertingPOToDomain() {
        // Arrange
        SellerPO po = new SellerPO();
        po.setId(SELLER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("李四");

        // Act
        Seller domain = SellerPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(domain);
        assertEquals(SELLER_ID, domain.getId());
        assertEquals(SELLER_ID, domain.getSellerInfo().getSellerId());
        assertEquals(ACCOUNT_ID, domain.getAccountInfo().getAccountId());
        assertEquals("李四", domain.getSellerInfo().getName());
        assertNull(domain.getSellerInfo().getPhone());
        assertNull(domain.getSellerInfo().getShopName());
        assertNull(domain.getSellerInfo().getStatus());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.setCreatedAt(CREATED_AT);
        seller.setUpdatedAt(UPDATED_AT);
        seller.setVersion(VERSION);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setSellerId(SELLER_ID);
        seller.getSellerInfo().setName("王五");
        seller.getSellerInfo().setPhone("13900000003");
        seller.getSellerInfo().setShopName("兰州精选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        SellerPO po = SellerPOConverter.INSTANCE.toPO(seller);

        // Assert
        assertNotNull(po);
        assertEquals(SELLER_ID, po.getId());
        assertEquals(ACCOUNT_ID, po.getAccountId());
        assertEquals("王五", po.getName());
        assertEquals("13900000003", po.getPhone());
        assertEquals("兰州精选旗舰店", po.getShopName());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldHandleNullNestedValueObjectsWhenConvertingDomainToPO() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("王五");

        // Act
        SellerPO po = SellerPOConverter.INSTANCE.toPO(seller);

        // Assert
        assertNotNull(po);
        assertEquals(SELLER_ID, po.getId());
        assertEquals(ACCOUNT_ID, po.getAccountId());
        assertEquals("王五", po.getName());
        assertNull(po.getPhone());
        assertNull(po.getShopName());
        assertNull(po.getStatus());
    }
}
