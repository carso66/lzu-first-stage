package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface ProductRepository {

    /** 按主键查询完整商品聚合，包含全部 SKU。 */
    Optional<Product> findById(Long id);

    /** 分页查询商品聚合并批量回填 SKU，关键词、状态和类目可选。无匹配时返回空分页。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatusEnum status, Long categoryId);

    /** 新增商品聚合及其全部 SKU，返回已回填商品和 SKU 主键的聚合。 */
    Product save(Product product);

    /** 按规格主键加载所属商品聚合，规格不存在时返回空。 */
    Optional<Product> findBySkuId(Long skuId);

    /** 对启用且余量充足的规格原子扣减正整数件数，以影响行数判断成功。 */
    boolean deductStock(Long skuId, int quantity);

    /** 原子回补单个 SKU 的库存，以影响行数确认写入。 */
    boolean restoreStock(Long skuId, int quantity);

    /** 仅更新商品状态及相应审计字段。 */
    void updateStatus(Long id, ProductStatusEnum status);
}
