package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：ProductConverter（值对象包装/拆包与非法入参）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductConverterTest {

    private final ProductConverter converter = ProductConverter.INSTANCE;

    private static SkuRequest skuRequest(Long price, Integer stock) {
        SkuRequest sku = new SkuRequest();
        sku.setSpec("颜色:白");
        sku.setPrice(price);
        sku.setStock(stock);
        return sku;
    }

    private static Sku sku(long price, int stock) {
        Sku sku = new Sku();
        sku.setId(50L);
        sku.setProductId(5L);
        sku.setSpec("颜色:白");
        sku.setPrice(new Price(price));
        sku.setStock(new Stock(stock));
        sku.setStatus(1);
        return sku;
    }

    @Test
    void toDomainShouldWrapValueObjects() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("连衣裙");
        request.setCategoryId(2L);
        request.setAttributes(Map.of("颜色", "白"));
        request.setSkus(List.of(skuRequest(9900L, 3)));

        Product product = converter.toDomain(request);

        assertEquals("连衣裙", product.getName());
        assertEquals(2L, product.getCategoryId());
        assertEquals("白", product.getAttributes().get("颜色"));
        assertEquals(1, product.getSkus().size());
        assertEquals(9900L, product.getSkus().get(0).getPrice().getValue());
        assertEquals(3, product.getSkus().get(0).getStock().getValue());
        assertNull(product.getStatus());
        assertNull(product.getSkus().get(0).getProductId());
    }

    @Test
    void toDomainShouldRejectNonPositivePrice() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("连衣裙");
        request.setCategoryId(2L);
        request.setSkus(List.of(skuRequest(0L, 3)));

        BizException ex = assertThrows(BizException.class, () -> converter.toDomain(request));

        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void toResponseShouldFlattenSkuValueObjects() {
        Product product = new Product();
        product.setId(5L);
        product.setName("连衣裙");
        product.setCategoryId(2L);
        product.setStatus("DRAFT");
        product.setSkus(List.of(sku(9900L, 3)));

        ProductResponse response = converter.toResponse(product);

        assertEquals(5L, response.getId());
        assertEquals("DRAFT", response.getStatus());
        assertEquals(1, response.getSkus().size());
        assertEquals(9900L, response.getSkus().get(0).getPrice());
        assertEquals(3, response.getSkus().get(0).getStock());
    }

    @Test
    void toSkuResponseShouldFlattenValueObjects() {
        SkuResponse response = converter.toSkuResponse(sku(9900L, 3));

        assertEquals(50L, response.getId());
        assertEquals(5L, response.getProductId());
        assertEquals(9900L, response.getPrice());
        assertEquals(3, response.getStock());
    }

    @Test
    void toSkuResponseListShouldMapAllItems() {
        List<SkuResponse> list = converter.toSkuResponseList(List.of(sku(100L, 1), sku(200L, 2)));

        assertEquals(2, list.size());
        assertEquals(200L, list.get(1).getPrice());
    }
}
