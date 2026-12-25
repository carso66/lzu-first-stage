package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

/**
 * <p> @description 商品聚合的领域门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface ProductDomainFacade {

    /** 新增商品和全部销售规格，返回已回填主键的聚合。 */
    Product create(Product product);

    /** 获取包含全部规格的商品，缺失时抛出商品不存在异常。 */
    Product getById(Long id);

    /** 分页返回完整商品聚合，可按名称、状态及类目筛选。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatusEnum status, Long categoryId);

    /** 变更商品上下架状态。 */
    void updateStatus(Long id, ProductStatusEnum status);

    /** 查询指定规格，缺失时抛出 SKU 不存在异常。 */
    Sku getSku(Long skuId);

    /** 扣减指定规格库存，余量不足或不可售时抛出业务异常。 */
    void deductStock(Long skuId, int quantity);

    /** 校验回补数量并原子增加库存，处理规格缺失或写入失败。 */
    void restoreStock(Long skuId, int quantity);
}
