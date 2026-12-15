package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口（方法签名在第 5 步补齐）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductRepository {
    Optional<Product> findById(Long id);
    PageResult<Product> page(int page, int size, String keyword, String status);
    Product save(Product product);
    void updateStatus(Long id, String status);
}
