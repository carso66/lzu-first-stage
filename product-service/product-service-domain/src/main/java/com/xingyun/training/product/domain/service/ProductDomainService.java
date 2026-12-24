package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品发布、上架及库存扣减的领域规则。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class ProductDomainService {

    private static final int MIN_STOCK_CHANGE_QUANTITY = 1;

    private ProductDomainService() {
    }

    /** 校验发布商品所需的启用类目、必填属性和规格。 */
    public static void validateForPublish(Product product, Category category, List<AttributeTemplate> templates) {
        validateProductAndCategory(product, category);
        validateRequiredAttributes(product.getAttributes(), templates);
        List<Sku> skus = product.getSkus();
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        for (Sku sku : skus) {
            if (!hasValidPriceAndStock(sku)) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
        }
    }

    /** 复检上架条件，包含至少一个启用且库存非负的规格。 */
    public static void validateForOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        validateProductAndCategory(product, category);
        validateRequiredAttributes(product.getAttributes(), templates);
        List<Sku> skus = product.getSkus();
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        boolean hasAvailableSku = skus.stream().anyMatch(ProductDomainService::isAvailableForOnShelf);
        if (!hasAvailableSku) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 校验库存扣减数量至少为 1。 */
    public static void validateDeductQuantity(int quantity) {
        validateStockQuantity(quantity);
    }

    /** 校验库存变更数量为正整数。 */
    public static void validateStockQuantity(int quantity) {
        if (quantity < MIN_STOCK_CHANGE_QUANTITY) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    private static void validateProductAndCategory(Product product, Category category) {
        if (product == null || category == null || category.getStatus() != CommonStatusEnum.ENABLED) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    private static void validateRequiredAttributes(Map<String, String> attributes, List<AttributeTemplate> templates) {
        if (templates == null || templates.isEmpty()) {
            return;
        }
        for (AttributeTemplate template : templates) {
            if (template == null || !Boolean.TRUE.equals(template.getRequired())) {
                continue;
            }
            String templateName = template.getName();
            String value = (attributes == null || templateName == null) ? null : attributes.get(templateName);
            if (value == null || value.isBlank()) {
                throw new BizException(ProductServiceErrorCode.ATTRIBUTE_REQUIRED);
            }
        }
    }

    private static boolean hasValidPriceAndStock(Sku sku) {
        if (sku == null) {
            return false;
        }
        Price price = sku.getPrice();
        Stock stock = sku.getStock();
        return price != null && price.getCents() != null && price.getCents() > 0L
                && stock != null && stock.getQuantity() != null && stock.getQuantity() >= 0;
    }

    private static boolean isAvailableForOnShelf(Sku sku) {
        return hasValidPriceAndStock(sku) && sku.getStatus() == CommonStatusEnum.ENABLED;
    }
}
