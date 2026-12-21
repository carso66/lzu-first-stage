package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：AttributeTemplatePOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class AttributeTemplatePOConverterTest {

    private static final long ID = 1L;
    private static final long CATEGORY_ID = 10L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        AttributeTemplate domainResult = AttributeTemplatePOConverter.INSTANCE.toDomain(null);
        AttributeTemplatePO poResult = AttributeTemplatePOConverter.INSTANCE.toPO(null);
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(ID);
        po.setCategoryId(CATEGORY_ID);
        po.setName("颜色");
        po.setOptions("[\"红色\",\"蓝色\"]");
        po.setSkuDimension(1);
        po.setRequiredFlag(1);
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        AttributeTemplate domain = AttributeTemplatePOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals(CATEGORY_ID, domain.getCategoryId());
        assertEquals("颜色", domain.getName());
        assertEquals(List.of("红色", "蓝色"), domain.getOptions());
        assertTrue(domain.getSkuDimension());
        assertTrue(domain.getRequired());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
    }

    @Test
    void shouldConvertPOToDomainWithNullOptionalFields() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(ID);
        po.setCategoryId(CATEGORY_ID);
        po.setName("颜色");
        po.setOptions(null);
        po.setSkuDimension(null);
        po.setRequiredFlag(null);

        AttributeTemplate domain = AttributeTemplatePOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals("颜色", domain.getName());
        assertNull(domain.getOptions());
        assertNull(domain.getSkuDimension());
        assertNull(domain.getRequired());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        AttributeTemplate domain = new AttributeTemplate();
        domain.setId(ID);
        domain.setCategoryId(CATEGORY_ID);
        domain.setName("颜色");
        domain.setOptions(List.of("红色"));
        domain.setSkuDimension(true);
        domain.setRequired(false);
        domain.setCreatedAt(CREATED_AT);
        domain.setUpdatedAt(UPDATED_AT);
        domain.setVersion(VERSION);

        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(domain);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals(CATEGORY_ID, po.getCategoryId());
        assertEquals("颜色", po.getName());
        assertEquals("[\"红色\"]", po.getOptions());
        assertEquals(1, po.getSkuDimension());
        assertEquals(0, po.getRequiredFlag());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldConvertDomainToPOWithNullOptionalFields() {
        AttributeTemplate domain = new AttributeTemplate();
        domain.setId(ID);
        domain.setCategoryId(CATEGORY_ID);
        domain.setName("颜色");
        domain.setOptions(null);
        domain.setSkuDimension(null);
        domain.setRequired(null);

        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(domain);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals("颜色", po.getName());
        assertNull(po.getOptions());
        assertNull(po.getSkuDimension());
        assertNull(po.getRequiredFlag());
    }
}