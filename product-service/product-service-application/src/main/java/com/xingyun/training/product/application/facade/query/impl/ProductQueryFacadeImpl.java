package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductResponseConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.service.ProductDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/** 读取商品详情、分页列表和供交易侧使用的 SKU 数据。 */
@Service
@RequiredArgsConstructor
public class ProductQueryFacadeImpl implements ProductQueryFacade {
    private final ProductDomainFacade products;
    private final SkuDomainFacade skus;

    @Override
    public ProductResponse detail(Long productId) {
        Product product = products.getById(productId);
        product.setSkus(skus.listByProductId(productId));
        return ProductResponseConverter.INSTANCE.toResponse(product);
    }

    /** 一次补齐本页的规格列表。 */
    @Override
    public PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId) {
        if (page < 1 || size < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "页码和每页条数必须大于 0");
        }
        var result = products.page(page, size, keyword, parseStatus(status), categoryId);
        var ids = result.getList().stream().map(Product::getId).toList();
        var byProduct = skus.listByProductIds(ids).stream().collect(Collectors.groupingBy(Sku::getProductId));
        result.getList().forEach(product -> product.setSkus(byProduct.getOrDefault(product.getId(), List.of())));
        var responses = result.getList().stream().map(ProductResponseConverter.INSTANCE::toResponse).toList();
        return PageResult.of(responses, result.getTotal(), result.getPage(), result.getSize());
    }

    /** W3 需要商品上架且规格启用后的组合状态。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        Sku sku = skus.getById(skuId);
        Product product = products.getById(sku.getProductId());
        SkuResponse response = ProductResponseConverter.INSTANCE.toResponse(sku);
        boolean saleable = product.getStatus() == ProductStatus.ON && ProductDomainService.isEnabled(sku);
        response.setStatus((saleable ? CommonStatus.ENABLED : CommonStatus.DISABLED).getCode());
        return response;
    }

    private ProductStatus parseStatus(String text) {
        if (text == null) {
            return null;
        }
        try {
            return ProductStatus.valueOf(text);
        } catch (IllegalArgumentException exception) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品状态只能是 DRAFT、ON 或 OFF");
        }
    }
}
