package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品读操作门面：分页参数归一与状态码校验在入口一次做完，往下只传合法值。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    private final ProductDomainFacade productDomainFacade;

    public ProductQueryFacadeImpl(ProductDomainFacade productDomainFacade) {
        this.productDomainFacade = productDomainFacade;
    }

    /**
     * 商品详情：聚合根 + 全部 SKU。
     */
    @Override
    public ProductResponse detail(ProductIdRequest request) {
        return ProductConverter.INSTANCE.toResponse(productDomainFacade.getById(request.getId()));
    }

    /**
     * 商品分页：page/size 越界统一归一到合法区间，status 由领域门面按 4102 校验。
     */
    @Override
    public PageResult<ProductResponse> page(ProductPageRequest request) {
        ProductPageRequest query = request == null ? new ProductPageRequest() : request;
        int page = Math.max(query.getPage(), PageConstants.DEFAULT_PAGE);
        int size = query.getSize() < PageConstants.MIN_SIZE
                ? PageConstants.DEFAULT_SIZE
                : Math.min(query.getSize(), PageConstants.MAX_SIZE);
        String keyword = query.getKeyword() == null || query.getKeyword().isBlank()
                ? null
                : query.getKeyword().trim();
        PageResult<Product> result = productDomainFacade.page(page, size, keyword, query.getStatus(),
                query.getCategoryId());
        List<ProductResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream().map(ProductConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }

    /**
     * 内部 SKU 查询：price/stock 从值对象拆回基本类型。
     */
    @Override
    public SkuResponse skuDetail(SkuDetailRequest request) {
        return ProductConverter.INSTANCE.toSkuResponse(productDomainFacade.getSku(request.getSkuId()));
    }
}
