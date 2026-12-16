package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * <p> @description 商品 Domain -> Response 转换器（静态 INSTANCE），含 SKU 列表映射。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductConverter {

    /** 静态转换器实例。 */
    public static final ProductConverter INSTANCE = new ProductConverter();

    private ProductConverter() {
    }

    /** 将商品聚合转换为响应对象（含 SKU 列表）。 */
    public ProductResponse toResponse(Product product) {
        if (product == null) {
            return null;
        }
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setCategoryId(product.getCategoryId());
        response.setStatus(product.getStatus() == null ? null : product.getStatus().name());
        if (product.getAttributes() != null) {
            response.setAttributes(new LinkedHashMap<>(product.getAttributes()));
        }
        List<Sku> skus = product.getSkus();
        response.setSkus(skus == null ? null : skus.stream().map(this::toSkuResponse).toList());
        return response;
    }

    /** 将 SKU 实体转换为响应对象。 */
    public SkuResponse toSkuResponse(Sku sku) {
        if (sku == null) {
            return null;
        }
        SkuResponse response = new SkuResponse();
        response.setId(sku.getId());
        response.setProductId(sku.getProductId());
        response.setSpec(sku.getSpec());
        response.setPrice(sku.getPrice());
        response.setStock(sku.getStock());
        response.setStatus(sku.getStatus());
        return response;
    }
}