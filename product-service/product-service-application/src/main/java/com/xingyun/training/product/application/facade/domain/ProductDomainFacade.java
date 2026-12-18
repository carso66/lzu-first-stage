package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import java.util.function.Consumer;

/** 协调商品规则与商品仓储。 */
public interface ProductDomainFacade {
    Product getById(Long id);

    /**
     * 按 ID 加锁读取商品，用于协调上架、下架与扣减库存。
     * 调用方须在本地写事务内调用，商品行锁在事务结束时释放。
     *
     * @param id 商品 ID
     * @return 当前商品
     */
    Product getByIdForUpdate(Long id);

    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);

    Product save(Product product);

    void update(Long id, Consumer<Product> changes);
}
