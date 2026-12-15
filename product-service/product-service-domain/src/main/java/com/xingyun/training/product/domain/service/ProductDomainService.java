package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Collection;

/**
 * <p> @description 商品领域规则：发布与上架的校验规则，无状态静态方法。
 * <p> 本步（第 4 步）只定义签名，方法体在第 9 步实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductDomainService {

    private ProductDomainService() {
    }

    /**
     * 发布校验：类目启用、必填属性齐全（4004）、至少 1 个 SKU、价格为正（4402）、库存非负（4403）。
     *
     * @param product                待发布商品（含 SKU 列表）
     * @param category               所属类目
     * @param requiredAttributeNames 该类目下所有必填属性的名称集合
     */
    public static void validatePublish(Product product, Category category, Collection<String> requiredAttributeNames) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }

    /**
     * 上架校验：在发布校验基础上，要求至少 1 个启用且库存非负的 SKU（4103）。
     */
    public static void validateOnShelf(Product product, Category category, Collection<String> requiredAttributeNames) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }
}
