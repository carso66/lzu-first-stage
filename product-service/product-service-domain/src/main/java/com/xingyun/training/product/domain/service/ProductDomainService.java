package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品领域服务：发布校验、上架复检与库存扣减数量校验。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductDomainService {

    /** SKU 启用状态码。 */
    private static final int SKU_ENABLED = 1;

    private ProductDomainService() {
    }

    /** 发布商品：校验启用类目、必填属性、至少一个 SKU，以及价格/库存合法。 */
    public static void validateForPublish(Product product, Category category, List<AttributeTemplate> templates) {
        assertCategoryEnabled(category);
        assertRequiredAttributes(product, templates);
        if (product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "至少需要一个 SKU");
        }
        for (Sku sku : product.getSkus()) {
            // 值对象在构造时即校验价格为正整数、库存为非负整数
            Price.of(sku.getPrice());
            Stock.of(sku.getStock());
        }
    }

    /** 上架复检：类目启用、必填属性齐全，且至少一个启用且库存非负的 SKU。 */
    public static void validateForOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        assertCategoryEnabled(category);
        assertRequiredAttributes(product, templates);
        boolean hasAvailableSku = product.getSkus() != null && product.getSkus().stream()
                .anyMatch(sku -> sku.getStatus() != null && sku.getStatus() == SKU_ENABLED
                        && sku.getStock() != null && sku.getStock() >= 0);
        if (!hasAvailableSku) {
            throw new BizException(ErrorCode.PARAM_ERROR, "无可用 SKU，禁止上架");
        }
    }

    /** 校验库存扣减数量至少为 1。 */
    public static void validateDeductQuantity(int quantity) {
        if (quantity < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "扣减数量至少为 1");
        }
    }

    private static void assertCategoryEnabled(Category category) {
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目已禁用");
        }
    }

    private static void assertRequiredAttributes(Product product, List<AttributeTemplate> templates) {
        if (templates == null || templates.isEmpty()) {
            return;
        }
        Map<String, String> attributes = product.getAttributes();
        for (AttributeTemplate template : templates) {
            if (Boolean.TRUE.equals(template.getRequired())) {
                String value = attributes == null ? null : attributes.get(template.getName());
                if (value == null || value.isBlank()) {
                    throw new BizException(ErrorCode.ATTRIBUTE_REQUIRED,
                            "缺少必填属性：" + template.getName());
                }
            }
        }
    }
}
