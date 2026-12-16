package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.List;

/**
 * <p> @description 商品发布、上架及库存扣减的领域规则。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class ProductDomainService {

    private ProductDomainService() {
    }

    /** 校验发布商品所需的启用类目、必填属性和规格。 */
    public static void validateForPublish(Product product, Category category, List<AttributeTemplate> templates) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }

    /** 复检上架条件，包含至少一个启用且库存非负的规格。 */
    public static void validateForOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }

    /** 校验库存扣减数量至少为 1。 */
    public static void validateDeductQuantity(int quantity) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }
}
