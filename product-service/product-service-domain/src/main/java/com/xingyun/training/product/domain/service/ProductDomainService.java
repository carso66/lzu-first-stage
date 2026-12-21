package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.List;

/**
 * <p> @description 商品领域规则（发布校验、上架复检）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductDomainService {

    private ProductDomainService() {
    }

    /** 发布校验：类目启用、必填属性齐全(4004)、至少 1 SKU、价格 Long 分非负、库存非负。 */
    public static void validatePublish(Product product, Category category, List<AttributeTemplate> templates) {
        assertCategoryEnabled(category);
        assertRequiredAttributes(product, templates);
        if (product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        for (Sku sku : product.getSkus()) {
            if (sku.getPrice() == null || sku.getPrice() < 0) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            if (sku.getStock() == null || sku.getStock() < 0) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
        }
    }

    /** 上架复检：类目启用、必填属性齐全、至少 1 个启用且库存非负的 SKU。 */
    public static void validateOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        assertCategoryEnabled(category);
        assertRequiredAttributes(product, templates);
        boolean hasAvailableSku = product.getSkus() != null && product.getSkus().stream()
                .anyMatch(s -> s.getStatus() != null && s.getStatus() == 1
                        && s.getStock() != null && s.getStock() >= 0);
        if (!hasAvailableSku) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 类目必须存在且启用，否则 CATEGORY_NOT_FOUND(4001)。 */
    private static void assertCategoryEnabled(Category category) {
        if (category == null || category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    /** 必填属性齐全：required 为 true 的模板，商品属性值必须非空，否则 ATTRIBUTE_REQUIRED(4004)。 */
    private static void assertRequiredAttributes(Product product, List<AttributeTemplate> templates) {
        if (templates == null || templates.isEmpty()) {
            return;
        }
        for (AttributeTemplate template : templates) {
            if (template.getRequired() == null || !template.getRequired()) {
                continue;
            }
            String value = product.getAttributes() == null ? null : product.getAttributes().get(template.getName());
            if (value == null || value.isBlank()) {
                throw new BizException(ProductServiceErrorCode.ATTRIBUTE_REQUIRED);
            }
        }
    }
}
