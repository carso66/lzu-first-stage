package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：CategoryPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class CategoryPOConverterTest {

    private static final long CATEGORY_ID = 3L;
    private static final long PARENT_ID = 2L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int LEVEL = 3;
    private static final int SORT = 10;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        CategoryPO nullPo = null;
        Category nullDomain = null;

        // Act
        Category domain = CategoryPOConverter.INSTANCE.toDomain(nullPo);
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domain);
        assertNull(po);
    }

    @Test
    void shouldRoundTripCategoryBetweenDomainAndPO() {
        // Arrange
        Category source = new Category();
        source.setId(CATEGORY_ID);
        source.setParentId(PARENT_ID);
        source.setName("T恤");
        source.setLevel(LEVEL);
        source.setSort(SORT);
        source.setStatus(CommonStatusEnum.ENABLED);
        source.setCreatedAt(CREATED_AT);
        source.setUpdatedAt(UPDATED_AT);
        source.setVersion(VERSION);

        // Act
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(source);
        Category target = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(po);
        assertEquals(CATEGORY_ID, po.getId());
        assertEquals(PARENT_ID, po.getParentId());
        assertEquals("T恤", po.getName());
        assertEquals(LEVEL, po.getLevel());
        assertEquals(SORT, po.getSort());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), po.getStatus());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());

        assertNotNull(target);
        assertEquals(source, target);
    }

    @Test
    void shouldHandleNullStatusFields() {
        // Arrange
        Category domain = new Category();
        domain.setId(CATEGORY_ID);
        domain.setName("服装");

        CategoryPO po = new CategoryPO();
        po.setId(CATEGORY_ID);
        po.setName("服装");

        // Act
        CategoryPO convertedPo = CategoryPOConverter.INSTANCE.toPO(domain);
        Category convertedDomain = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(convertedPo);
        assertNull(convertedPo.getStatus());
        assertNotNull(convertedDomain);
        assertNull(convertedDomain.getStatus());
    }

    @Test
    void shouldThrowParamErrorWhenPOStatusIsInvalid() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(CATEGORY_ID);
        po.setStatus(99);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryPOConverter.INSTANCE.toDomain(po));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}
