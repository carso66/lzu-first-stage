package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：ProductTest。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class ProductTest {

    @Test
    void productHoldsSkus() {
        // Arrange
        Sku sku = new Sku();
        sku.setPrice(Price.of(1990L));
        sku.setStock(Stock.of(10));

        Product product = new Product();
        product.setName("测试商品");
        product.setStatus(ProductStatusEnum.DRAFT);

        // Act
        product.setSkus(List.of(sku));

        // Assert
        assertEquals("测试商品", product.getName());
        assertEquals(ProductStatusEnum.DRAFT, product.getStatus());
        assertEquals(1, product.getSkus().size());
        assertEquals(Price.of(1990L), product.getSkus().get(0).getPrice());
        assertEquals(Stock.of(10), product.getSkus().get(0).getStock());
    }
}
