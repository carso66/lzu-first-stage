package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

/**
 * <p> @description 商品领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductDomainFacade {

    /** 发布落库（SPU + SKU 组装落库）。 */
    Product create(Product product);

    /** 按 id 查商品并组装 SKU 列表，不存在抛 PRODUCT_NOT_FOUND(4101)。 */
    Product getById(Long id);

    /** 修改商品状态（上架/下架）。 */
    void updateStatus(Long id, ProductStatus status);

    /** 商品分页（keyword/status/categoryId）。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
}
