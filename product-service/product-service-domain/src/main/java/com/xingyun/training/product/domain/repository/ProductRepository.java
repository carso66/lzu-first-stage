package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import java.util.List;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductRepository {
    Optional<Product> findById(Long id);
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
    Product save(Product product);
    void updateStatus(Long id, ProductStatus status);
    List<Product> findByCategoryId(Long categoryId);
}
