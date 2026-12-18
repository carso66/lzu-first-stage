package com.xingyun.training.product.common.constants;

/** 商品服务的 HTTP 路径。 */
public final class ProductApiConstants {
    public static final String CATEGORY_BASE = "/api/categories";
    public static final String CATEGORY_ITEM = "/api/categories/{id}";
    public static final String CATEGORY_TREE = "/api/categories/tree";
    public static final String ATTRIBUTE_TEMPLATES = "/api/attribute-templates";
    public static final String PRODUCT_BASE = "/api/products";
    public static final String PRODUCT_ITEM = "/api/products/{id}";
    public static final String PRODUCT_PAGE = "/api/products/page";
    public static final String PRODUCT_ON = "/api/products/{id}/on";
    public static final String PRODUCT_OFF = "/api/products/{id}/off";
    public static final String SKU_DETAIL = "/internal/skus/{skuId}";
    public static final String SKU_DEDUCT = "/internal/skus/{skuId}/deduct";

    private ProductApiConstants() {
    }
}
