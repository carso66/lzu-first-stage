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

    /** 常量类不需要创建实例 */
    private ProductApiConstants() {
    }

    /** 类目树查询的相对路径，与CATEGORY_BASE 组合使用 */
    public static final String CATEGORY_TREE_PATH = "/tree";

    /** 指定类目的相对路径，与 CATEGORY_BASE 组合用于修改接口。 */
    public static final String CATEGORY_ID_PATH = "/{id}";
}
