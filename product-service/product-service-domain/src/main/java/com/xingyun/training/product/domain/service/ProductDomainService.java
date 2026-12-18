package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.List;
import java.util.Map;

/** 商品领域规则，具体校验在第 9 步实现。 */
public final class ProductDomainService {

    private ProductDomainService() {
    }

    /** 检查模板要求的必填属性是否都有非空值。 */
    public static void validateRequiredAttributes(List<AttributeTemplate> templates,
                                                  Map<String, String> attributes) {
        throw new UnsupportedOperationException("TODO: 校验必填属性");
    }

    /** 检查规格列表以及各 SKU 的价格和库存。 */
    public static void validateSkus(List<Sku> skus) {
        throw new UnsupportedOperationException("TODO: 校验 SKU 合法性");
    }

    /** 发布前校验类目、必填属性和规格。 */
    public static void validateForPublish(Product product, Category category,
                                          List<AttributeTemplate> templates) {
        throw new UnsupportedOperationException("TODO: 校验商品发布条件");
    }

    /** 上架时根据当前类目、模板和可用规格重新校验。 */
    public static void validateForOnShelf(Product product, Category category,
                                          List<AttributeTemplate> templates) {
        throw new UnsupportedOperationException("TODO: 复检商品上架条件");
    }

    /** 每次扣减的数量至少为 1。 */
    public static void validateDeductQuantity(Integer quantity) {
        throw new UnsupportedOperationException("TODO: 校验库存扣减数量");
    }
}
