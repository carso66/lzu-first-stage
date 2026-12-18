package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.application.facade.domain.DomainFacade;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DomainFacadeImpl implements DomainFacade {
    private final CategoryRepository categories;
    private final AttributeTemplateRepository templates;
    private final ProductRepository products;
    private final SkuRepository skus;
    private final CategoryDomainService categoryService;
    private final ProductDomainService productService;

    public DomainFacadeImpl(CategoryRepository categories, AttributeTemplateRepository templates,
                            ProductRepository products, SkuRepository skus) {
        this.categories = categories;
        this.templates = templates;
        this.products = products;
        this.skus = skus;
        this.categoryService = new CategoryDomainService(categories);
        this.productService = new ProductDomainService(categories, templates, products, skus);
    }

    @Override public Category createCategory(Category category) { return categoryService.create(category); }
    @Override public Category updateCategory(Long id, Category category) { return categoryService.update(id, category); }
    @Override public List<Category> categoryTree() { return categories.findAll(); }
    @Override public AttributeTemplate createTemplate(AttributeTemplate template) { return productService.createTemplate(template); }
    @Override public List<AttributeTemplate> listTemplates(Long categoryId) { return templates.listByCategoryId(categoryId); }

    @Override
    public Product publish(Product product) {
        productService.publish(product);
        Product saved = products.save(product);
        for (Sku sku : product.getSkus()) {
            sku.setProductId(saved.getId());
            skus.save(sku);
        }
        return saved;
    }

    @Override public void onShelf(Long productId) { productService.onShelf(productId); }
    @Override public void offShelf(Long productId) { productService.offShelf(productId); }
    @Override public Optional<Product> findProduct(Long id) { return products.findById(id); }
    @Override public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        return products.page(page, size, keyword, status, categoryId);
    }
    @Override public Optional<Sku> findSku(Long skuId) { return skus.findById(skuId); }
    @Override public List<Sku> findSkus(Long productId) { return skus.findByProductId(productId); }
    @Override public boolean deductStock(Long skuId, int quantity) { return skus.deductStock(skuId, quantity); }
    @Override public void validateSkuForDeduction(Sku sku) { productService.validateSkuForDeduction(sku); }
}
