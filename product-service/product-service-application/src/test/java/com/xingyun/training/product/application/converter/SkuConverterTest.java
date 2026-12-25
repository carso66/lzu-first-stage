package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：SkuConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class SkuConverterTest {

    @Test
    void shouldReturnNullWhenInputIsNull() {
        SkuResponse response = SkuConverter.INSTANCE.toResponse(null);
        assertNull(response);
    }

    @Test
    void shouldConvertToResponseWithAllFields() {
        Sku sku = buildSku();

        SkuResponse response = SkuConverter.INSTANCE.toResponse(sku);

        assertEquals(200L, response.getId());
        assertEquals(100L, response.getProductId());
        assertEquals("256G 黑色", response.getSpec());
        assertEquals(699900L, response.getPrice());
        assertEquals(50, response.getStock());
        assertEquals(1, response.getStatus());
        assertEquals("iPhone 15", response.getProductName());
    }

    @Test
    void shouldConvertToResponseWithNullFields() {
        Sku sku = new Sku();
        sku.setId(200L);

        SkuResponse response = SkuConverter.INSTANCE.toResponse(sku);

        assertNotNull(response);
        assertEquals(200L, response.getId());
        assertNull(response.getProductId());
        assertNull(response.getSpec());
        assertNull(response.getPrice());
        assertNull(response.getStock());
        assertNull(response.getStatus());
        assertNull(response.getProductName());
    }

    private Sku buildSku() {
        Sku sku = new Sku();
        sku.setId(200L);
        sku.setProductId(100L);
        sku.setSpec("256G 黑色");
        sku.setPrice(699900L);
        sku.setStock(50);
        sku.setStatus(1);
        sku.setProductName("iPhone 15");
        return sku;
    }
}
