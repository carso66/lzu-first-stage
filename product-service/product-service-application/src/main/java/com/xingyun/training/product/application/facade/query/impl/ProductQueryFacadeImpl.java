package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品读操作门面实现。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    private final ProductDomainFacade productDomainFacade;

    /** 查询商品详情，包含全部 SKU。 */
    @Override
    public ProductResponse detail(Long id) {
        Product product = productDomainFacade.getById(id);
        return ProductConverter.INSTANCE.toResponse(product);
    }

    /** 分页查询商品，校验页码、每页条数及可选状态枚举。 */
    @Override
    public PageResult<ProductResponse> page(
            int page,
            int size,
            String keyword,
            String status,
            Long categoryId) {
        if (page <= 0 || size <= 0) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        ProductStatusEnum statusEnum = status == null ? null : ProductStatusEnum.from(status);
        PageResult<Product> result = productDomainFacade.page(page, size, keyword, statusEnum, categoryId);
        List<ProductResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream()
                .map(ProductConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }

    /** 查询交易规格详情。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        Sku sku = productDomainFacade.getSku(skuId);
        return ProductConverter.INSTANCE.toSkuResponse(sku);
    }
}
