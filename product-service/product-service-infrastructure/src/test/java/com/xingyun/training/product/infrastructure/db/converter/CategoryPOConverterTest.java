package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：CategoryPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class CategoryPOConverterTest {

    private static final long ID = 1L;
    private static final long PARENT_ID = 0L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        Category domainResult = CategoryPOConverter.INSTANCE.toDomain(null);
        CategoryPO poResult = CategoryPOConverter.INSTANCE.toPO(null);
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        CategoryPO po = new CategoryPO();
        po.setId(ID);
        po.setParentId(PARENT_ID);
        po.setName("手机");
        po.setLevel(1);
        po.setSort(10);
        po.setStatus(CommonStatus.ENABLED.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        Category domain = CategoryPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals(PARENT_ID, domain.getParentId());
        assertEquals("手机", domain.getName());
        assertEquals(1, domain.getLevel());
        assertEquals(10, domain.getSort());
        assertEquals(CommonStatus.ENABLED, domain.getStatus());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
    }

    @Test
    void shouldConvertPOToDomainWithNullStatus() {
        CategoryPO po = new CategoryPO();
        po.setId(ID);
        po.setName("手机");
        po.setStatus(null);

        Category domain = CategoryPOConverter.INSTANCE.toDomain(po);

        assertNotNull(domain);
        assertEquals(ID, domain.getId());
        assertEquals("手机", domain.getName());
        assertNull(domain.getStatus());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        Category category = new Category();
        category.setId(ID);
        category.setParentId(PARENT_ID);
        category.setName("手机");
        category.setLevel(1);
        category.setSort(10);
        category.setStatus(CommonStatus.ENABLED);
        category.setCreatedAt(CREATED_AT);
        category.setUpdatedAt(UPDATED_AT);
        category.setVersion(VERSION);

        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals(PARENT_ID, po.getParentId());
        assertEquals("手机", po.getName());
        assertEquals(1, po.getLevel());
        assertEquals(10, po.getSort());
        assertEquals(CommonStatus.ENABLED.getCode(), po.getStatus());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldConvertDomainToPOWithNullStatus() {
        Category category = new Category();
        category.setId(ID);
        category.setName("手机");
        category.setStatus(null);

        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);

        assertNotNull(po);
        assertEquals(ID, po.getId());
        assertEquals("手机", po.getName());
        assertNull(po.getStatus());
    }
}