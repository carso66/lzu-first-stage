package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：ProductConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class ProductConverterTest {

    @Test
    void shouldReturnNullWhenInputIsNull() {
        ProductResponse response = ProductConverter.INSTANCE.toResponse(null);
        assertNull(response);
    }

    @Test
    void shouldConvertToResponseWithAllFields() {
        Product product = buildProduct();

        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);

        assertEquals(100L, response.getId());
        assertEquals("iPhone 15", response.getName());
        assertEquals(10L, response.getCategoryId());
        assertEquals("ON", response.getStatus());
        assertEquals(Map.of("颜色", "红色"), response.getAttributes());
        assertNotNull(response.getSkus());
        assertEquals(1, response.getSkus().size());
        SkuResponse skuResp = response.getSkus().get(0);
        assertEquals(200L, skuResp.getId());
        assertEquals(100L, skuResp.getProductId());
        assertEquals("256G 黑色", skuResp.getSpec());
        assertEquals(699900L, skuResp.getPrice());
        assertEquals(50, skuResp.getStock());
        assertEquals(1, skuResp.getStatus());
    }

    @Test
    void shouldConvertToResponseWithNullStatus() {
        Product product = buildProduct();
        product.setStatus(null);

        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);

        assertNotNull(response);
        assertNull(response.getStatus());
    }

    private Product buildProduct() {
        Sku sku = new Sku();
        sku.setId(200L);
        sku.setProductId(100L);
        sku.setSpec("256G 黑色");
        sku.setPrice(699900L);
        sku.setStock(50);
        sku.setStatus(1);

        Product product = new Product();
        product.setId(100L);
        product.setName("iPhone 15");
        product.setCategoryId(10L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(Map.of("颜色", "红色"));
        product.setSkus(List.of(sku));
        return product;
    }
}