package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 商品仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductRepository {
    /**
     * 按商品 ID 普通查询，用于商品详情等读取场景。
     *
     * @param id 商品 ID
     * @return 找到的商品，商品不存在时返回空结果
     */
    Optional<Product> findById(Long id);

    /**
     * 按商品 ID 加锁读取，供上架、下架和扣减库存使用。
     * 调用方须在本地写事务内调用，商品行锁在事务结束时释放。
     *
     * @param id 商品 ID
     * @return 查询到的商品，商品不存在时返回空结果
     */
    Optional<Product> findByIdForUpdate(Long id);

    /**
     * 按商品名称、状态和类目分页查询商品。
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param keyword 商品名称关键词，可省略
     * @param status 商品状态，可省略
     * @param categoryId 类目 ID，可省略
     * @return 商品分页结果
     */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);

    /**
     * 新增商品，并将生成的商品 ID 回填到领域对象。
     *
     * @param product 待新增的商品
     * @return 已回填商品 ID 的商品
     */
    Product save(Product product);

    /**
     * 按 ID 局部更新商品，例如只修改上下架状态。
     * 仓储应用变更后只写入发生变化的字段。
     *
     * @param id 商品 ID
     * @param changes 对商品对象执行的字段修改
     */
    void update(Long id, Consumer<Product> changes);
}
