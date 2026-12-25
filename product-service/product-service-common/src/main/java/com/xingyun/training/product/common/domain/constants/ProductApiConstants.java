package com.xingyun.training.product.common.domain.constants;

/**
 * <p> @description 商品服务 HTTP 路径常量，避免 Controller/Facade 中重复写字符串。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductApiConstants {

    /** API 路径通配符（拦截器拦截范围） */
    public static final String API_PATH_PATTERN = "/api/**";
    /** 内部接口路径通配符（拦截器拦截范围） */
    public static final String INTERNAL_PATH_PATTERN = "/internal/**";

    /** 类目基础路径 */
    public static final String CATEGORY_BASE = "/api/categories";
    /** 属性模板基础路径 */
    public static final String ATTRIBUTE_TEMPLATE_BASE = "/api/attribute-templates";
    /** 商品基础路径 */
    public static final String PRODUCT_BASE = "/api/products";
    /** SKU 内部接口基础路径 */
    public static final String SKU_INTERNAL_BASE = "/internal/skus";

    /** 相对路径：树 */
    public static final String PATH_TREE = "/tree";
    /** 相对路径：分页 */
    public static final String PATH_PAGE = "/page";
    /** 相对路径：详情 */
    public static final String PATH_DETAIL = "/{id}";
    /** 相对路径：上架 */
    public static final String PATH_ON = "/{id}/on";
    /** 相对路径：下架 */
    public static final String PATH_OFF = "/{id}/off";
    /** 相对路径：SKU 详情 */
    public static final String PATH_SKU_DETAIL = "/{skuId}";
    /** 相对路径：扣库存 */
    public static final String PATH_DEDUCT = "/{skuId}/deduct";
    /** 相对路径：回补库存 */
    public static final String PATH_RESTORE = "/{skuId}/restore";

    /** 路径变量：id */
    public static final String VAR_ID = "id";
    /** 路径变量：skuId */
    public static final String VAR_SKU_ID = "skuId";

    /** 类目树 */
    public static final String CATEGORY_TREE = CATEGORY_BASE + "/tree";
    /** 商品分页 */
    public static final String PRODUCT_PAGE = PRODUCT_BASE + "/page";

    private ProductApiConstants() {
    }
}