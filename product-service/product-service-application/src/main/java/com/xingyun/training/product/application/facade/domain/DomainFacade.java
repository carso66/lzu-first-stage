package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.List;
import java.util.Optional;

public interface DomainFacade {
    Category createCategory(Category category);
    Category updateCategory(Long id, Category category);
    List<Category> categoryTree();
    AttributeTemplate createTemplate(AttributeTemplate template);
    List<AttributeTemplate> listTemplates(Long categoryId);
    Product publish(Product product);
    void onShelf(Long productId);
    void offShelf(Long productId);
    Optional<Product> findProduct(Long id);
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
    Optional<Sku> findSku(Long skuId);
    List<Sku> findSkus(Long productId);
    boolean deductStock(Long skuId, int quantity);
    void validateSkuForDeduction(Sku sku);
}
