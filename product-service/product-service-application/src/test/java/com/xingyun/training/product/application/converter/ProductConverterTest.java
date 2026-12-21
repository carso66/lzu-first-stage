package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 商品 Domain -> Response 转换器测试（值对象解包、状态与可售派生）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductConverterTest {

    @Test
    void mapsProductWithSkusAttributesAndStatus() {
        // Arrange
        Product product = new Product();
        product.setId(1L);
        product.setName("纯棉短袖T恤");
        product.setCategoryId(2L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(Map.of("颜色", "白色"));

        Sku sku = new Sku();
        sku.setId(10L);
        sku.setProductId(1L);
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(5));
        sku.setStatus(1);
        product.setSkus(List.of(sku));

        // Act
        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);

        // Assert
        assertEquals("ON", response.getStatus());
        assertEquals("纯棉短袖T恤", response.getName());
        assertEquals("白色", response.getAttributes().get("颜色"));
        assertEquals(1, response.getSkus().size());
        assertEquals(9900L, response.getSkus().get(0).getPrice());
        assertEquals(5, response.getSkus().get(0).getStock());
        assertEquals("白色 M 码", response.getSkus().get(0).getSpec());
        assertEquals("ON", response.getSkus().get(0).getProductStatus());
        assertTrue(response.getSkus().get(0).getAvailable());
    }

    @Test
    void derivesUnavailableForDraftDisabledOrZeroStock() {
        Product product = new Product();
        product.setStatus(ProductStatus.DRAFT);
        Sku sku = new Sku();
        sku.setStatus(1);
        sku.setStock(Stock.of(1));
        assertFalse(ProductConverter.INSTANCE.toSkuResponse(sku, product).getAvailable());

        product.setStatus(ProductStatus.ON);
        sku.setStatus(0);
        assertFalse(ProductConverter.INSTANCE.toSkuResponse(sku, product).getAvailable());

        sku.setStatus(1);
        sku.setStock(Stock.of(0));
        assertFalse(ProductConverter.INSTANCE.toSkuResponse(sku, product).getAvailable());
    }

    @Test
    void handlesNullInputs() {
        assertNull(ProductConverter.INSTANCE.toResponse(null));
        assertNull(ProductConverter.INSTANCE.toSkuResponse(null));
        assertNull(ProductConverter.INSTANCE.toSkuResponse(null, null));
    }
}
