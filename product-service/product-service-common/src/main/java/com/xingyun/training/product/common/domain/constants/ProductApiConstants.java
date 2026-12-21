package com.xingyun.training.product.common.domain.constants;

/**
 * 商品服务的 HTTP 接口路径常量
 *
 * @author 令小刚
 * @date 2026-12-17
 */
public class ProductApiConstants {

    /** 类目接口的基础路径 */
    public static final String CATEGORY_BASE = "/api/categories";

    /** 属性模板新增和列表共用的基础路径，通过 HTTP 方法区分读写。 */
    public static final String ATTRIBUTE_TEMPLATE_BASE = "/api/attribute-templates";

    /** 商品发布、查询和上下架入口的基础路径。 */
    public static final String PRODUCT_BASE = "/api/products";

    /** 指定商品的相对路径，不复用其他聚合的路径常量。 */
    public static final String PRODUCT_ID_PATH = "/{id}";

    /** 商品分页静态路径，与详情的动态编号路径区分。 */
    public static final String PRODUCT_PAGE_PATH = "/page";

    /** 本人上架的相对路径，编号来自路径，无请求体。 */
    public static final String PRODUCT_ON_SHELF_PATH = "/{id}/on";

    /** 本人下架的相对路径，与上架使用独立动作入口。 */
    public static final String PRODUCT_OFF_SHELF_PATH = "/{id}/off";

    /** 交易侧内部SKU查询与扣减入口，沿用内部路径Token认证。 */
    public static final String INTERNAL_SKU_BASE = "/internal/skus";

    /** 单个SKU查询路径，编号与商品编号独立。 */
    public static final String SKU_ID_PATH = "/{skuId}";

    /** 条件扣库存路径，与查询通过HTTP方法和后缀区分。 */
    public static final String SKU_DEDUCT_PATH = "/{skuId}/deduct";

    /** 常量类不需要创建实例 */
    private ProductApiConstants() {
    }

    /** 类目树查询的相对路径，与CATEGORY_BASE 组合使用 */
    public static final String CATEGORY_TREE_PATH = "/tree";

    /** 指定类目的相对路径，与 CATEGORY_BASE 组合用于修改接口。 */
    public static final String CATEGORY_ID_PATH = "/{id}";
}
