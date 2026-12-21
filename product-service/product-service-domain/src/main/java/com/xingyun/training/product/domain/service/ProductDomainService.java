package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p> @description 商品领域服务：发布校验、上架复检与库存扣减规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductDomainService {

    /** SKU 启用状态码。 */
    private static final int SKU_ENABLED = 1;

    private ProductDomainService() {
    }

    /** 发布商品：校验启用类目、必填属性、名称、至少一个 SKU，以及规格/状态合法并规范化。 */
    public static void validateForPublish(Product product, Category category, List<AttributeTemplate> templates) {
        if (product == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        assertCategoryEnabled(category);
        if (product.getName() == null || product.getName().isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        product.setName(product.getName().trim());
        assertRequiredAttributes(product, templates);
        if (product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        for (Sku sku : product.getSkus()) {
            if (sku == null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            if (sku.getSpec() == null || sku.getSpec().isBlank()) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            sku.setSpec(sku.getSpec().trim());
            if (sku.getPrice() == null || sku.getStock() == null || sku.getStock().getQuantity() < 0) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            if (sku.getStatus() == null || (sku.getStatus() != 0 && sku.getStatus() != SKU_ENABLED)) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
        }
    }

    /** 上架复检：类目启用、必填属性齐全，且至少一个启用且库存非负的 SKU。 */
    public static void validateForOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        assertCategoryEnabled(category);
        assertRequiredAttributes(product, templates);
        boolean hasAvailableSku = product.getSkus() != null && product.getSkus().stream()
                .filter(Objects::nonNull)
                .anyMatch(sku -> sku.getStatus() != null && sku.getStatus() == SKU_ENABLED
                        && sku.getStock() != null && sku.getStock().getQuantity() >= 0);
        if (!hasAvailableSku) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 校验库存扣减数量至少为 1。 */
    public static void validateDeductQuantity(int quantity) {
        if (quantity < 1) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /**
     * 校验 SKU 可扣减：所属商品必须处于 ON（已上架），且目标 SKU 存在并启用。
     * 商品未上架、已下架或 SKU 禁用按库存不足拒绝（4202）；SKU 不存在抛 4201。
     */
    public static void validateDeductible(Product product, Long skuId) {
        if (product == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        if (product.getStatus() != ProductStatus.ON) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        Sku target = product.getSkus() == null ? null : product.getSkus().stream()
                .filter(Objects::nonNull)
                .filter(sku -> Objects.equals(sku.getId(), skuId))
                .findFirst().orElse(null);
        if (target == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        if (target.getStatus() == null || target.getStatus() != SKU_ENABLED) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    private static void assertCategoryEnabled(Category category) {
        if (category == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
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
                    throw new BizException(ProductServiceErrorCode.ATTRIBUTE_REQUIRED);
                }
            }
        }
    }
}
