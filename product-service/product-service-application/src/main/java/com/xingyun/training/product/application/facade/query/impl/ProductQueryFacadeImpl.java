package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    private final ProductDomainFacade products;
    private final SkuDomainFacade skus;

    public ProductQueryFacadeImpl(ProductDomainFacade products, SkuDomainFacade skus) {
        this.products = products;
        this.skus = skus;
    }

    @Override
    public ProductResponse detail(Long id) {
        return ProductConverter.INSTANCE.toResponse(products.getById(id));
    }

    @Override
    public PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId) {
        if (page < 1 || size < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "页码和每页条数必须大于零");
        }
        PageResult<Product> result = products.page(page, size, keyword, parseStatus(status), categoryId);
        List<ProductResponse> list = result.getList().stream()
                .map(ProductConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }

    private ProductStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ProductStatus.valueOf(status.strip());
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品状态应为 DRAFT、ON 或 OFF");
        }
    }

    @Override
    public SkuResponse getSku(Long skuId) {
        return ProductConverter.INSTANCE.toSkuResponse(skus.getById(skuId));
    }
}
