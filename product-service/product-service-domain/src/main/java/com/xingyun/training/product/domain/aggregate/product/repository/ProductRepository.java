package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductRepository {
    /** 只读取商品主表；完整 SKU 由商品领域门面统一补齐。 */
    Optional<Product> findById(Long id);
    /** 保留原分页契约，筛选和分页边界在对应批次完善。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status);
    /** 只新增主表并回填主键，不在仓储内部保存 SKU 或覆盖更新整对象。 */
    Product save(Product product);
    /** 只修改状态及更新时间，不覆盖其他字段。 */
    void updateStatus(Long id, ProductStatus status);
}
