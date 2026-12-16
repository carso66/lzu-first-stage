package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 商品 Domain -> Response 转换器测试（状态与 SKU 列表）。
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
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of("颜色", "白色"));

        Sku sku = new Sku();
        sku.setId(10L);
        sku.setProductId(1L);
        sku.setSpec("白色 M 码");
        sku.setPrice(9900L);
        sku.setStock(5);
        sku.setStatus(1);
        product.setSkus(List.of(sku));

        // Act
        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);

        // Assert
        assertEquals("DRAFT", response.getStatus());
        assertEquals("纯棉短袖T恤", response.getName());
        assertEquals("白色", response.getAttributes().get("颜色"));
        assertEquals(1, response.getSkus().size());
        assertEquals(9900L, response.getSkus().get(0).getPrice());
        assertEquals("白色 M 码", response.getSkus().get(0).getSpec());
    }
}
