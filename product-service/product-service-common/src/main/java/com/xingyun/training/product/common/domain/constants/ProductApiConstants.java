package com.xingyun.training.product.common.domain.constants;

/**
 * <p> @description 商品服务 HTTP 和 Feign 共享路径。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class ProductApiConstants {

    /** 需要鉴权的业务接口路径模式。 */
    public static final String API_PATH_PATTERN = "/api/**";

    /** 需要鉴权的内部接口路径模式。 */
    public static final String INTERNAL_PATH_PATTERN = "/internal/**";

    /** 新增类目。 */
    public static final String CATEGORIES = "/api/categories";

    /** 修改类目。 */
    public static final String CATEGORY_DETAIL = "/api/categories/{id}";

    /** 查询类目树。 */
    public static final String CATEGORY_TREE = "/api/categories/tree";

    /** 属性模板集合。 */
    public static final String ATTRIBUTE_TEMPLATES = "/api/attribute-templates";

    /** 发布商品。 */
    public static final String PRODUCTS = "/api/products";

    /** 查询商品详情。 */
    public static final String PRODUCT_DETAIL = "/api/products/{id}";

    /** 分页查询商品。 */
    public static final String PRODUCT_PAGE = "/api/products/page";

    /** 上架商品。 */
    public static final String PRODUCT_ON = "/api/products/{id}/on";

    /** 下架商品。 */
    public static final String PRODUCT_OFF = "/api/products/{id}/off";

    /** 查询交易规格。 */
    public static final String SKU_DETAIL = "/internal/skus/{skuId}";

    /** 扣减规格库存。 */
    public static final String SKU_DEDUCT = "/internal/skus/{skuId}/deduct";

    /** 单 SKU 原子回补库存接口。 */
    public static final String SKU_RESTORE = "/internal/skus/{skuId}/restore";

    private ProductApiConstants() {
    }
}
