package com.xingyun.training.product.application.vo;

import java.util.List;
import java.util.Map;

/** HTTP 响应字段，供调用方直接读取。金额以分为单位。 */
public final class ProductViews {
    private ProductViews() {
    }

    public record Category(Long id, Long parentId, String name, Integer level, Integer sort, Integer status,
                           List<Category> children) {
    }

    public record Template(Long id, Long categoryId, String name, List<String> options, Boolean skuDimension,
                           Boolean required) {
    }

    public record Product(Long id, String name, Long categoryId, String status, Map<String, String> attributes,
                          List<Sku> skus) {
    }

    public record Sku(Long id, Long productId, String spec, Long price, Integer stock, Integer status) {
    }
}
