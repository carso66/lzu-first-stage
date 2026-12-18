package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：ProductPOConverterTest，验证商品状态枚举与 attributes JSON 往返转换。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class ProductPOConverterTest {

    private static final long PRODUCT_ID = 100L;
    private static final long CATEGORY_ID = 3L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 2;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        ProductPO nullPo = null;
        Product nullDomain = null;

        // Act
        Product domain = ProductPOConverter.INSTANCE.toDomain(nullPo);
        ProductPO po = ProductPOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domain);
        assertNull(po);
    }

    @Test
    void shouldRoundTripProductWithAttributesJsonAndStatus() {
        // Arrange
        Map<String, String> attrs = new LinkedHashMap<>();
        attrs.put("颜色", "白色、黑色");
        attrs.put("尺码", "M、L");
        attrs.put("面料", "纯棉");

        Product source = new Product();
        source.setId(PRODUCT_ID);
        source.setName("纯棉短袖 T 恤");
        source.setCategoryId(CATEGORY_ID);
        source.setStatus(ProductStatusEnum.ON);
        source.setAttributes(attrs);
        source.setCreatedAt(CREATED_AT);
        source.setUpdatedAt(UPDATED_AT);
        source.setVersion(VERSION);

        // Act
        ProductPO po = ProductPOConverter.INSTANCE.toPO(source);
        Product target = ProductPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(po);
        assertEquals(PRODUCT_ID, po.getId());
        assertEquals("纯棉短袖 T 恤", po.getName());
        assertEquals(CATEGORY_ID, po.getCategoryId());
        assertEquals("ON", po.getStatus());
        assertEquals("{\"颜色\":\"白色、黑色\",\"尺码\":\"M、L\",\"面料\":\"纯棉\"}", po.getAttributes());

        assertNotNull(target);
        assertEquals(PRODUCT_ID, target.getId());
        assertEquals("纯棉短袖 T 恤", target.getName());
        assertEquals(CATEGORY_ID, target.getCategoryId());
        assertEquals(ProductStatusEnum.ON, target.getStatus());
        assertEquals(attrs, target.getAttributes());
        assertNull(target.getSkus());
        assertEquals(CREATED_AT, target.getCreatedAt());
        assertEquals(UPDATED_AT, target.getUpdatedAt());
        assertEquals(VERSION, target.getVersion());
    }

    @Test
    void shouldHandleNullAndBlankAttributesAndNullStatus() {
        // Arrange
        Product domain = new Product();
        domain.setId(PRODUCT_ID);
        domain.setName("基础商品");

        ProductPO blankAttrPo = new ProductPO();
        blankAttrPo.setId(PRODUCT_ID);
        blankAttrPo.setAttributes("   ");

        // Act
        ProductPO po = ProductPOConverter.INSTANCE.toPO(domain);
        Product fromNullPo = ProductPOConverter.INSTANCE.toDomain(po);
        Product fromBlankPo = ProductPOConverter.INSTANCE.toDomain(blankAttrPo);

        // Assert
        assertNotNull(po);
        assertNull(po.getStatus());
        assertNull(po.getAttributes());

        assertNotNull(fromNullPo);
        assertNull(fromNullPo.getStatus());
        assertNull(fromNullPo.getAttributes());

        assertNotNull(fromBlankPo);
        assertNotNull(fromBlankPo.getAttributes());
        assertTrue(fromBlankPo.getAttributes().isEmpty());
    }

    @Test
    void shouldThrowParamErrorWhenStatusIsInvalid() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setId(PRODUCT_ID);
        po.setStatus("UNKNOWN");

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> ProductPOConverter.INSTANCE.toDomain(po));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowInternalErrorWhenAttributesJsonIsMalformed() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setId(PRODUCT_ID);
        po.setAttributes("[not-a-json-object]");

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> ProductPOConverter.INSTANCE.toDomain(po));

        // Assert
        assertEquals(ProductServiceErrorCode.INTERNAL_ERROR.getCode(), ex.getCode());
    }
}
