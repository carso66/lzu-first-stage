package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 商品/SKU PO 转换器测试：JSON 属性、状态严格解析与值对象包装/解包。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductSkuPOConverterTest {

    @Test
    void productRoundTripsAttributesAndStatus() {
        Product product = new Product();
        product.setId(1L);
        product.setName("T恤");
        product.setCategoryId(2L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(Map.of("颜色", "白色"));

        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        assertEquals("ON", po.getStatus());
        assertEquals("白色", ProductPOConverter.INSTANCE.toDomain(po).getAttributes().get("颜色"));
        assertEquals(ProductStatus.ON, ProductPOConverter.INSTANCE.toDomain(po).getStatus());

        po.setStatus("INVALID");
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductPOConverter.INSTANCE.toDomain(po)).getCode());
        assertNull(ProductPOConverter.INSTANCE.toPO(null));
        assertNull(ProductPOConverter.INSTANCE.toDomain(null));
    }

    @Test
    void skuRoundTripsValueObjectsAndNulls() {
        Sku sku = new Sku();
        sku.setId(10L);
        sku.setProductId(1L);
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(5));
        sku.setStatus(1);

        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        assertEquals(9900L, po.getPrice());
        assertEquals(5, po.getStock());
        Sku back = SkuPOConverter.INSTANCE.toDomain(po);
        assertEquals(9900L, back.getPrice().getCents());
        assertEquals(5, back.getStock().getQuantity());

        SkuPO invalid = new SkuPO();
        invalid.setPrice(0L);
        invalid.setStock(0);
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> SkuPOConverter.INSTANCE.toDomain(invalid)).getCode());

        Sku empty = new Sku();
        SkuPO emptyPo = SkuPOConverter.INSTANCE.toPO(empty);
        assertNull(emptyPo.getPrice());
        assertNull(emptyPo.getStock());
        assertNull(SkuPOConverter.INSTANCE.toPO(null));
        assertNull(SkuPOConverter.INSTANCE.toDomain(null));
    }
}
