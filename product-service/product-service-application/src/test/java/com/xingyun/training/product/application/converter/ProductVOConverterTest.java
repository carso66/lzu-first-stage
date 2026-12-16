package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：ProductVOConverter（含 SKU 列表逐项转换）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductVOConverterTest {

    private final ProductVOConverter converter = ProductVOConverter.INSTANCE;

    private static SkuResponse skuResponse() {
        SkuResponse response = new SkuResponse();
        response.setId(50L);
        response.setProductId(5L);
        response.setSpec("颜色:白");
        response.setPrice(9900L);
        response.setStock(3);
        response.setStatus(1);
        return response;
    }

    @Test
    void toVOShouldMapProductWithSkus() {
        ProductResponse response = new ProductResponse();
        response.setId(5L);
        response.setName("连衣裙");
        response.setCategoryId(2L);
        response.setStatus("DRAFT");
        response.setAttributes(Map.of("颜色", "白"));
        response.setSkus(List.of(skuResponse()));

        ProductResponseVO vo = converter.toVO(response);

        assertEquals(5L, vo.getId());
        assertEquals("DRAFT", vo.getStatus());
        assertEquals("白", vo.getAttributes().get("颜色"));
        assertEquals(1, vo.getSkus().size());
        assertEquals(9900L, vo.getSkus().get(0).getPrice());
    }

    @Test
    void toVOShouldMapSkuResponse() {
        SkuResponseVO vo = converter.toVO(skuResponse());

        assertEquals(50L, vo.getId());
        assertEquals(3, vo.getStock());
    }
}
