package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 类目持久化对象转换测试
 *
 * @author 令小刚
 * @date 2026-12-16
 */
class CategoryPOConverterTest {

    /** 测试 Category --> 数据库对象PO */
    @Test
    void toPOCopiesAllFields() {
        // Arrange
        Category category = new Category();
        category.setId(20L);
        category.setParentId(10L);
        category.setName("上衣");
        category.setLevel(2);
        category.setSort(5);
        category.setStatus(CommonStatus.ENABLED);
        category.setCreatedAt(1000L);
        category.setUpdatedAt(2000L);
        category.setVersion(3);

        // Act
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);

        // Assert
        assertEquals(20L, po.getId());
        assertEquals(10L, po.getParentId());
        assertEquals("上衣", po.getName());
        assertEquals(2, po.getLevel());
        assertEquals(5, po.getSort());
        assertEquals(1, po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
    }

    /** 数据库对象 PO --> Category */
    @Test
    void toDomainCopiesAllFields() {
        // Arrange: 模拟从数据库查询出来的记录
        CategoryPO po = new CategoryPO();
        po.setId(30L);
        po.setParentId(20L);
        po.setName("T恤");
        po.setLevel(3);
        po.setSort(8);
        po.setStatus(0);
        po.setCreatedAt(3000L);
        po.setUpdatedAt(4000L);
        po.setVersion(4);

        // Act
        Category category = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(30L, category.getId());
        assertEquals(20L, category.getParentId());
        assertEquals("T恤", category.getName());
        assertEquals(3, category.getLevel());
        assertEquals(8, category.getSort());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
        assertEquals(3000L, category.getCreatedAt());
        assertEquals(4000L, category.getUpdatedAt());
        assertEquals(4, category.getVersion());
    }

    /** 验证空对象输入 */
    @Test
    void toPOReturnsNullForNullInput() {
        assertNull(CategoryPOConverter.INSTANCE.toPO(null));
    }

    @Test
    void toDomainReturnsNullForNullInput() {
        assertNull(CategoryPOConverter.INSTANCE.toDomain(null));
    }

    /** 参数化测试 */
    @ParameterizedTest
    @CsvSource({
            "1, ENABLED",
            "0, DISABLED"
    })
    void convertsKnownStatusCodes(Integer code, CommonStatus status) {
        // Act + Assert: 分别验证两个方向
        assertEquals(
                code,
                CategoryPOConverter.INSTANCE.fromStatus(status)
        );

        assertEquals(
                status,
                CategoryPOConverter.INSTANCE.toStatus(code)
        );
    }

    /** 测试两个状态转换方法 */
    @Test
    void statusConversionPreservesNull() {
        assertNull(CategoryPOConverter.INSTANCE.fromStatus(null));
        assertNull(CategoryPOConverter.INSTANCE.toStatus(null));
    }

    /** 检查状态为空时，完整对象的转换 */
    @Test
    void objectConversionPreservesNullStatus() {
        // Arrange: 对象存在，但没有设置状态
        Category category = new Category();
        CategoryPO po = new CategoryPO();

        // Act
        CategoryPO convertedPO =
                CategoryPOConverter.INSTANCE.toPO(category);
        Category convertedCategory =
                CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNull(convertedPO.getStatus());
        assertNull(convertedCategory.getStatus());
    }

    /** 测试非法状态码：明确拒绝 */
    @ParameterizedTest
    @ValueSource(ints = {-1, 2, 9})
    void rejectsUnknownStatusCode(int code) {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setStatus(code);

        // Act: 通过完整对象转换，验证非法状态被拦截
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryPOConverter.INSTANCE.toDomain(po)
        );

        // Assert
        assertEquals(
                ErrorCode.PARAM_ERROR.getCode(),
                exception.getCode()
        );
    }

}

