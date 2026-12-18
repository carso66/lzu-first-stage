package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SkuPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class SkuPOConverterTest {

    private static final long ID = 200L;
    private static final long PRODUCT_ID = 100L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        Sku domainResult = SkuPOConverter.INSTANCE.toDomain(null);
        SkuPO poResult = SkuPOConverter.INSTANCE.toPO(null);
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        SkuPO po = new SkuPO();
        po.setId(ID);
        po.setProductId(PRODUCT_ID);
        po.setSpec("256G 黑色");
        po.setPrice(699900L);
        po.setStock(100);
        po.setStatus(1);
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        Sku domain = SkuPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals(PRODUCT_ID, domain.getProductId());
        assertEquals("256G 黑色", domain.getSpec());
        assertEquals(699900L, domain.getPrice());
        assertEquals(100, domain.getStock());
        assertEquals(1, domain.getStatus());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        Sku domain = new Sku();
        domain.setId(ID);
        domain.setProductId(PRODUCT_ID);
        domain.setSpec("256G 黑色");
        domain.setPrice(699900L);
        domain.setStock(100);
        domain.setStatus(1);
        domain.setCreatedAt(CREATED_AT);
        domain.setUpdatedAt(UPDATED_AT);
        domain.setVersion(VERSION);

        SkuPO po = SkuPOConverter.INSTANCE.toPO(domain);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals(PRODUCT_ID, po.getProductId());
        assertEquals("256G 黑色", po.getSpec());
        assertEquals(699900L, po.getPrice());
        assertEquals(100, po.getStock());
        assertEquals(1, po.getStatus());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldConvertPOToDomainWithNullFields() {
        SkuPO po = new SkuPO();
        po.setId(ID);

        Sku domain = SkuPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertNull(domain.getProductId());
        assertNull(domain.getSpec());
        assertNull(domain.getPrice());
        assertNull(domain.getStock());
        assertNull(domain.getStatus());
    }
}