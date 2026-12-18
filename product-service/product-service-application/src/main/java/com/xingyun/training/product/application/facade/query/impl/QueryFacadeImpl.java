package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.DomainFacade;
import com.xingyun.training.product.application.facade.query.QueryFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QueryFacadeImpl implements QueryFacade {
    private final DomainFacade domain;

    public QueryFacadeImpl(DomainFacade domain) {
        this.domain = domain;
    }

    @Override public List<Category> categoryTree() { return domain.categoryTree(); }
    @Override public List<AttributeTemplate> listTemplates(Long categoryId) { return domain.listTemplates(categoryId); }

    @Override
    public Product detail(Long id) {
        Product product = domain.findProduct(id).orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        product.setSkus(domain.findSkus(id));
        return product;
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(ErrorCode.PARAM_ERROR, "分页参数无效");
        }
        PageResult<Product> result = domain.page(page, size, keyword, status, categoryId);
        result.getList().forEach(product -> product.setSkus(domain.findSkus(product.getId())));
        return result;
    }

    @Override
    public Sku sku(Long id) {
        Sku sku = domain.findSku(id).orElseThrow(() -> new BizException(ErrorCode.SKU_NOT_FOUND));
        Product product = domain.findProduct(sku.getProductId())
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        if (product.getStatus() != ProductStatus.ON || !Integer.valueOf(1).equals(sku.getStatus())) {
            sku.setStatus(0);
        }
        return sku;
    }
}
