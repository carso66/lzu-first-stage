package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品领域规则：发布与上架的校验规则，无状态静态方法。
 * <p> 第 9 步补齐规则体：类目 4001、必填属性 4004、无可用 SKU 4103、价格 4402、库存 4403。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductDomainService {

    /** 可售状态码 */
    private static final int ON_SALE_CODE = CommonStatusEnum.ENABLED.getCode();

    private ProductDomainService() {
    }

    /**
     * 发布校验：类目启用、必填属性齐全（4004）、至少 1 个 SKU（4103）、价格为正（4402）、库存非负（4403）。
     *
     * @param product                待发布商品（含 SKU 列表）
     * @param category               所属类目
     * @param requiredAttributeNames 该类目下所有必填属性的名称集合
     */
    public static void validatePublish(Product product, Category category, Collection<String> requiredAttributeNames) {
        if (product == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        checkCategoryEnabled(category);
        checkRequiredAttributes(product, requiredAttributeNames);
        List<Sku> skus = product.getSkus();
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PRODUCT_NO_AVAILABLE_SKU);
        }
        for (Sku sku : skus) {
            checkSku(sku);
        }
    }

    /**
     * 上架校验：在发布校验基础上，要求至少 1 个启用且库存非负的 SKU（4103）。
     */
    public static void validateOnShelf(Product product, Category category, Collection<String> requiredAttributeNames) {
        validatePublish(product, category, requiredAttributeNames);
        boolean available = product.getSkus().stream().anyMatch(ProductDomainService::isOnSale);
        if (!available) {
            throw new BizException(ProductServiceErrorCode.PRODUCT_NO_AVAILABLE_SKU);
        }
    }

    /**
     * 类目必须存在且启用，否则按「类目不存在」拒绝。
     */
    private static void checkCategoryEnabled(Category category) {
        if (category == null || category.getStatus() == null
                || category.getStatus() != CommonStatusEnum.ENABLED.getCode()) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    /**
     * 必填属性逐个校验：缺失或空白都按「必填属性缺失」拒绝。
     */
    private static void checkRequiredAttributes(Product product, Collection<String> requiredAttributeNames) {
        if (requiredAttributeNames == null || requiredAttributeNames.isEmpty()) {
            return;
        }
        Map<String, String> attributes = product.getAttributes();
        for (String name : requiredAttributeNames) {
            String value = attributes == null || name == null ? null : attributes.get(name);
            if (value == null || value.isBlank()) {
                throw new BizException(ProductServiceErrorCode.ATTRIBUTE_REQUIRED);
            }
        }
    }

    /**
     * 单个 SKU 的发布底线：价格为正、库存非负（值对象为空按非法处理）。
     */
    private static void checkSku(Sku sku) {
        if (sku == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (sku.getPrice() == null || sku.getPrice().getValue() == null || sku.getPrice().getValue() <= 0) {
            throw new BizException(ProductServiceErrorCode.PRICE_INVALID);
        }
        if (sku.getStock() == null || sku.getStock().getValue() == null || sku.getStock().getValue() < 0) {
            throw new BizException(ProductServiceErrorCode.STOCK_INVALID);
        }
    }

    /**
     * 是否可售 SKU：状态启用且库存非负。
     */
    private static boolean isOnSale(Sku sku) {
        return sku != null && sku.getStatus() != null && sku.getStatus() == ON_SALE_CODE
                && sku.getStock() != null && sku.getStock().getValue() != null && sku.getStock().getValue() >= 0;
    }
}
