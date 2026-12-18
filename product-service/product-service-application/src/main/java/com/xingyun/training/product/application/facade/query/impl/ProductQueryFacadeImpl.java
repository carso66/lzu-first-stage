package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品读操作门面实现。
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

    /** 商品详情。 */
    @Override
    public ProductResponse detail(Long id) {
        Product product = productDomainFacade.getById(id);
        return ProductConverter.INSTANCE.toResponse(product);
    }

    /** 商品分页。 */
    @Override
    public PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId) {
        ProductStatus statusEnum = parseStatus(status);
        PageResult<Product> result = productDomainFacade.page(page, size, keyword, statusEnum, categoryId);
        List<ProductResponse> list = result.getList().stream()
                .map(ProductConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }

    /** 内部 SKU 查询。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        Sku sku = productDomainFacade.getSku(skuId);
        return ProductConverter.INSTANCE.toSkuResponse(sku);
    }

    /** 解析商品状态字符串，非法值抛参数错误。 */
    private ProductStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ProductStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的商品状态");
        }
    }
}
