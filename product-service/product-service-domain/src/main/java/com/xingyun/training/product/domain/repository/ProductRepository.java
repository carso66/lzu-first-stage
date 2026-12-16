package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口：以 Product 聚合（含 SKU）读写。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductRepository {

    /** 按商品 id 查询商品聚合（含全部 SKU）。 */
    Optional<Product> findById(Long id);

    /** 按 SKU id 查询其所属商品聚合（含全部 SKU）。 */
    Optional<Product> findBySkuId(Long skuId);

    /** 分页查询商品聚合（按关键词/状态/类目），并回填当页 SKU。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);

    /** 新增保存商品聚合并回填商品与 SKU 主键。 */
    Product save(Product product);

    /** 只更新商品上下架状态。 */
    void updateStatus(Long id, ProductStatus status);
}
