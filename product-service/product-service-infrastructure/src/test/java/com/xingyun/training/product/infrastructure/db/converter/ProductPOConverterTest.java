package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：ProductPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class ProductPOConverterTest {

    private static final long ID = 100L;
    private static final long CATEGORY_ID = 10L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        Product domainResult = ProductPOConverter.INSTANCE.toDomain(null);
        ProductPO poResult = ProductPOConverter.INSTANCE.toPO(null);
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        ProductPO po = new ProductPO();
        po.setId(ID);
        po.setName("iPhone 15");
        po.setCategoryId(CATEGORY_ID);
        po.setStatus("ON");
        po.setAttributes("{\"颜色\":\"红色\"}");
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        Product domain = ProductPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals("iPhone 15", domain.getName());
        assertEquals(CATEGORY_ID, domain.getCategoryId());
        assertEquals(ProductStatus.ON, domain.getStatus());
        assertEquals(Map.of("颜色", "红色"), domain.getAttributes());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
        assertNull(domain.getSkus());
    }

    @Test
    void shouldConvertPOToDomainWithNullOptionalFields() {
        ProductPO po = new ProductPO();
        po.setId(ID);
        po.setName("iPhone 15");
        po.setCategoryId(CATEGORY_ID);
        po.setStatus(null);
        po.setAttributes(null);

        Product domain = ProductPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals("iPhone 15", domain.getName());
        assertNull(domain.getStatus());
        assertNull(domain.getAttributes());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        Product domain = new Product();
        domain.setId(ID);
        domain.setName("iPhone 15");
        domain.setCategoryId(CATEGORY_ID);
        domain.setStatus(ProductStatus.DRAFT);
        domain.setAttributes(Map.of("颜色", "蓝色"));
        domain.setCreatedAt(CREATED_AT);
        domain.setUpdatedAt(UPDATED_AT);
        domain.setVersion(VERSION);

        ProductPO po = ProductPOConverter.INSTANCE.toPO(domain);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals("iPhone 15", po.getName());
        assertEquals(CATEGORY_ID, po.getCategoryId());
        assertEquals("DRAFT", po.getStatus());
        assertEquals("{\"颜色\":\"蓝色\"}", po.getAttributes());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldConvertDomainToPOWithNullOptionalFields() {
        Product domain = new Product();
        domain.setId(ID);
        domain.setName("iPhone 15");
        domain.setStatus(null);
        domain.setAttributes(null);

        ProductPO po = ProductPOConverter.INSTANCE.toPO(domain);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals("iPhone 15", po.getName());
        assertNull(po.getStatus());
        assertNull(po.getAttributes());
    }
}