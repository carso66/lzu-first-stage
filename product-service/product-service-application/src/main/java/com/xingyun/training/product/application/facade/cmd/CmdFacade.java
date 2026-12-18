package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;

public interface CmdFacade {
    Category createCategory(Category category);
    Category updateCategory(Long id, Category category);
    AttributeTemplate createTemplate(AttributeTemplate template);
    Product publish(Product product);
    void onShelf(Long productId);
    void offShelf(Long productId);
    boolean deductStock(Long skuId, int quantity);
}
