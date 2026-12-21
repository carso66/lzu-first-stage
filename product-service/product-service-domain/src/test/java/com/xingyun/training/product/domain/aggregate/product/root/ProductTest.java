package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：ProductTest。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class ProductTest {

    @Test
    void productHoldsSkus() {
        // Arrange：内部实体用值对象表达价格和库存。
        Sku sku = new Sku();
        sku.setPrice(Price.of(1990L));
        sku.setStock(Stock.of(10));

        // Act：聚合根持有内部实体。
        Product product = new Product();
        product.setName("测试商品");
        product.setStatus(ProductStatus.DRAFT);
        product.setSkus(List.of(sku));

        // Assert：保留原有模型测试目的，只适配聚合归位和值对象类型。
        assertEquals("测试商品", product.getName());
        assertEquals(ProductStatus.DRAFT, product.getStatus());
        assertEquals(1, product.getSkus().size());
        assertEquals(1990L, product.getSkus().get(0).getPrice().getValue());
        assertEquals(10, product.getSkus().get(0).getStock().getValue());
    }
}
