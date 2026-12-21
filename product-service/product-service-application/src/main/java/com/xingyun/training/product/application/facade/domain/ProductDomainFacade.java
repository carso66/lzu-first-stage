package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

/**
 * 商品单聚合能力，统一组合主表和内部 SKU 的仓储端口。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public interface ProductDomainFacade {
    /** 保存主表并逐条回填 productId 后保存全部 SKU，必须由外层事务 Cmd 调用。 */
    Product create(Product product);

    /** 主表不存在报 4101；存在则一次读取全部 SKU 组装完整聚合。 */
    Product getById(Long id);

    /** 主表分页后仅对本页商品一次批量加载全部SKU，保留total和顺序；空页不查SKU。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
}
