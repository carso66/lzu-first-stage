package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.List;

public interface QueryFacade {
    List<Category> categoryTree();
    List<AttributeTemplate> listTemplates(Long categoryId);
    Product detail(Long id);
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
    Sku sku(Long id);
}
