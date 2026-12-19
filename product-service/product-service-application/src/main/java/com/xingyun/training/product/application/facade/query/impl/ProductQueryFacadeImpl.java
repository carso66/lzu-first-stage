package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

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

    /** 商品分页，严格校验分页边界。 */
    @Override
    public PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        ProductStatus statusEnum = parseStatus(status);
        PageResult<Product> result = productDomainFacade.page(page, size, keyword, statusEnum, categoryId);
        List<ProductResponse> list = result.getList().stream()
                .map(ProductConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }

    /** 内部 SKU 查询：同时返回所属商品状态与派生可售状态。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        Product product = productDomainFacade.getBySkuId(skuId);
        Sku sku = product.getSkus() == null ? null : product.getSkus().stream()
                .filter(Objects::nonNull)
                .filter(item -> Objects.equals(item.getId(), skuId))
                .findFirst().orElse(null);
        if (sku == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        return ProductConverter.INSTANCE.toSkuResponse(sku, product);
    }

    /** 解析商品状态字符串，非法值抛参数错误。 */
    private ProductStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return ProductStatus.from(status.trim());
    }
}
