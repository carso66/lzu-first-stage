package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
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
        Sku sku = new Sku();
        sku.setPrice(1990L);
        sku.setStock(10);

        Product product = new Product();
        product.setName("测试商品");
        product.setStatus(ProductStatus.DRAFT);
        product.setSkus(List.of(sku));

        assertEquals("测试商品", product.getName());
        assertEquals(ProductStatus.DRAFT, product.getStatus());
        assertEquals(1, product.getSkus().size());
        assertEquals(1990L, product.getSkus().get(0).getPrice());
    }
}