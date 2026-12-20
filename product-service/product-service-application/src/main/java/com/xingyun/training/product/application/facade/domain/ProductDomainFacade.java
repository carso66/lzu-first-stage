package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;

/** 商品领域门面。 */
public interface ProductDomainFacade {

    /** 保存商品及其全部 SKU。 */
    Product create(Product product);

    /** 查询商品并回填 SKU，商品不存在时抛出 PRODUCT_NOT_FOUND。 */
    Product getById(Long id);

    /** 分页查询商品，按本页商品 ID 批量查询并回填 SKU。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);

    /** 只更新商品的上下架状态。 */
    void updateStatus(Long id, ProductStatus status);

    /** 在库存扣减事务中确认商品仍处于上架状态。 */
    boolean isOnShelfForDeduction(Long id);
}
