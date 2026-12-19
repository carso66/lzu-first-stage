package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.product.Sku;

import java.util.Optional;

/**
 * <p> @description SKU 仓储接口（只读查询与条件扣减，新增 SKU 仅经 Product 聚合）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuRepository {

    Optional<Sku> findById(Long id);

    /**
     * 条件更新扣减库存：同一条 SQL 校验 SKU 启用、所属商品 ON、库存充足。
     *
     * @return 影响行数 &gt; 0 表示扣减成功
     */
    boolean deductStock(Long skuId, int quantity);
}
