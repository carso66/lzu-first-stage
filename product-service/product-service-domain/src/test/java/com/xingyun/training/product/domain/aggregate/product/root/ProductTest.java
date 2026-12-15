package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：Product 聚合根持有 SKU 实体与值对象，状态只存 code。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductTest {

    @Test
    void productHoldsSkusAndStatusAsCode() {
        // Arrange
        Sku sku = new Sku();
        sku.setSpec("颜色:白;尺码:M");
        sku.setPrice(Price.of(1990L));
        sku.setStock(Stock.of(10));
        sku.setStatus(1);

        Product product = new Product();
        product.setName("测试商品");
        product.setStatus(ProductStatusEnum.DRAFT.getCode());
        product.setSkus(List.of(sku));

        // Act
        Sku actual = product.getSkus().get(0);

        // Assert
        assertEquals("测试商品", product.getName());
        assertEquals("DRAFT", product.getStatus());
        assertEquals(1, product.getSkus().size());
        assertEquals(Price.of(1990L), actual.getPrice());
        assertEquals(Stock.of(10), actual.getStock());
        assertEquals(1, actual.getStatus());
    }
}
