package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;

import java.util.Map;

public class ProductDomainService {
    private final CategoryRepository categories;
    private final AttributeTemplateRepository templates;
    private final ProductRepository products;
    private final SkuRepository skus;

    public ProductDomainService(CategoryRepository categories, AttributeTemplateRepository templates,
                                ProductRepository products, SkuRepository skus) {
        this.categories = categories;
        this.templates = templates;
        this.products = products;
        this.skus = skus;
    }

    public AttributeTemplate createTemplate(AttributeTemplate template) {
        Category category = categories.findById(template.getCategoryId())
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
        if (templates.existsName(category.getId(), template.getName())) {
            throw new BizException(ErrorCode.ATTRIBUTE_NAME_EXISTS);
        }
        template.setSkuDimension(Boolean.TRUE.equals(template.getSkuDimension()));
        template.setRequired(Boolean.TRUE.equals(template.getRequired()));
        return templates.save(template);
    }

    public Product publish(Product product) {
        requireEnabledCategory(product.getCategoryId());
        validateAttributes(product.getCategoryId(), product.getAttributes());
        if (product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品至少需要一个 SKU");
        }
        product.setStatus(ProductStatus.DRAFT);
        return product;
    }

    public void onShelf(Long productId) {
        Product product = products.findById(productId)
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        requireEnabledCategory(product.getCategoryId());
        validateAttributes(product.getCategoryId(), product.getAttributes());
        boolean hasAvailableSku = skus.findByProductId(productId).stream()
                .anyMatch(sku -> Integer.valueOf(1).equals(sku.getStatus())
                        && sku.getStock() != null && sku.getStock().quantity() >= 0);
        if (!hasAvailableSku) {
            throw new BizException(ErrorCode.PARAM_ERROR, "上架至少需要一个可用 SKU");
        }
        products.updateStatus(productId, ProductStatus.ON);
    }

    public void offShelf(Long productId) {
        if (products.findById(productId).isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        products.updateStatus(productId, ProductStatus.OFF);
    }

    public void validateSkuForDeduction(Sku sku) {
        Product product = products.findById(sku.getProductId())
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        if (product.getStatus() != ProductStatus.ON || !Integer.valueOf(1).equals(sku.getStatus())) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    private Category requireEnabledCategory(Long categoryId) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.CATEGORY_DISABLED);
        }
        return category;
    }

    private void validateAttributes(Long categoryId, Map<String, String> values) {
        for (AttributeTemplate template : templates.listByCategoryId(categoryId)) {
            if (Boolean.TRUE.equals(template.getRequired())
                    && (values == null || values.get(template.getName()) == null
                    || values.get(template.getName()).isBlank())) {
                throw new BizException(ErrorCode.ATTRIBUTE_REQUIRED,
                        "缺少必填属性：" + template.getName());
            }
        }
    }
}
