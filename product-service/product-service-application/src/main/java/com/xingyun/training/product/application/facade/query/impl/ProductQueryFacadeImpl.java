package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品查询门面实现。
 */
@Service
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    private final ProductDomainFacade productDomainFacade;

    public ProductQueryFacadeImpl(ProductDomainFacade productDomainFacade) {
        this.productDomainFacade = productDomainFacade;
    }

    @Override
    public ProductResponse detail(Long id) {
        return ProductConverter.INSTANCE.toResponse(productDomainFacade.getById(id));
    }

    @Override
    public PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId) {
        int normalizedPage = page < PageConstants.DEFAULT_PAGE ? PageConstants.DEFAULT_PAGE : page;
        int normalizedSize = size < PageConstants.MIN_SIZE
                ? PageConstants.DEFAULT_SIZE
                : Math.min(size, PageConstants.MAX_SIZE);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        ProductStatus productStatus = ProductStatus.from(status);

        PageResult<Product> result = productDomainFacade.page(
                normalizedPage, normalizedSize, normalizedKeyword, productStatus, categoryId);

        List<ProductResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream().map(ProductConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), normalizedPage, normalizedSize);
    }
}
