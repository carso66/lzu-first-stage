package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

/**
 * <p> @description 商品领域门面：聚合根与聚合内 SKU 的原子能力。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductDomainFacade {

    /**
     * 创建商品聚合（SPU + SKU 同事务落库，状态 DRAFT）。
     */
    Product create(Product product);

    /**
     * 按 id 查询商品聚合（含全部 SKU），不存在抛 PRODUCT_NOT_FOUND。
     */
    Product getById(Long id);

    /**
     * 商品分页查询。
     */
    PageResult<Product> page(int page, int size, String keyword, String status, Long categoryId);

    /**
     * 修改商品售卖状态（单字段更新）。
     */
    void updateStatus(Long id, String status);

    /**
     * 按 SKU id 查询 SKU，不存在抛 SKU_NOT_FOUND。
     */
    Sku getSku(Long skuId);

    /**
     * 条件更新扣减库存；余量不足或不可售抛 STOCK_NOT_ENOUGH。
     */
    void deductStock(Long skuId, Integer quantity);
}
