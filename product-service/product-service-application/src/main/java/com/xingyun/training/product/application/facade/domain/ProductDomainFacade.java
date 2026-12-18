package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

/**
 * <p> @description 商品领域门面：只操作 Product 聚合（含 SKU）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductDomainFacade {

    /** 保存商品聚合（SPU + SKU）。 */
    Product create(Product product);

    /** 按 id 查询商品聚合，缺失抛 PRODUCT_NOT_FOUND。 */
    Product getById(Long id);

    /** 按 SKU id 查询其所属商品聚合，缺失抛 SKU_NOT_FOUND。 */
    Product getBySkuId(Long skuId);

    /** 分页查询商品聚合。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);

    /** 更新商品上下架状态。 */
    void updateStatus(Long id, ProductStatus status);

    /** 按 id 查询单个 SKU，缺失抛 SKU_NOT_FOUND。 */
    Sku getSku(Long skuId);

    /** 条件更新扣减库存；SKU 不存在抛 4201，库存不足抛 4202。 */
    boolean deductStock(Long skuId, int quantity);
}
