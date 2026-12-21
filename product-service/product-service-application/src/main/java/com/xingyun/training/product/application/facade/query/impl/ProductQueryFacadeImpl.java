package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;

/**
 * 商品详情与分页只读编排，不附加卖家专属权限；HTTP登录检查由入口沿用现有机制。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Service
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    /** 单聚合读取统一由商品领域门面负责。 */
    private final ProductDomainFacade productDomainFacade;

    /** 注入领域门面，不直接绕过它读仓储。 */
    public ProductQueryFacadeImpl(ProductDomainFacade productDomainFacade) {
        this.productDomainFacade = productDomainFacade;
    }

    /** 完整读取后使用真实静态转换器，任何读取/转换异常都不返回部分详情。 */
    @Override
    public ProductResponse detail(Long id) {
        return ProductConverter.INSTANCE.toResponse(productDomainFacade.getById(id));
    }

    /** 单次SKU读取加单次主表读取，正常不可售仍返回详情，不请求用户服务或加载完整商品。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        Sku sku = productDomainFacade.getSkuById(skuId);
        Product product = productDomainFacade.getSkuProduct(sku);
        boolean sellable = ProductDomainService.isSkuSellable(product, sku);
        return ProductConverter.INSTANCE.toSkuResponse(sku, product.getStatus(), sellable);
    }

    /** 校验原始请求并解析状态，再交领域门面读取完整页；不修改调用方的请求对象。 */
    @Override
    public PageResult<ProductResponse> page(ProductPageRequest request) {
        if (request == null || request.getPage() == null || request.getSize() == null
                || request.getPage() < 1 || request.getSize() < 1 || request.getSize() > PageConstants.MAX_SIZE
                || (request.getCategoryId() != null && request.getCategoryId() <= 0)) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductStatus status = parseStatus(request.getStatus());
        String keyword = request.getKeyword() == null ? null : request.getKeyword().trim();
        if (keyword != null && keyword.isBlank()) {
            keyword = null;
        }
        return ProductConverter.INSTANCE.toResponsePage(productDomainFacade.page(request.getPage(), request.getSize(),
                keyword, status, request.getCategoryId()));
    }

    /** 仅null表示未筛选，未知字符串（包括空白/错误大小写）不静默忽略或猜测。 */
    private ProductStatus parseStatus(String value) {
        if (value == null) {
            return null;
        }
        try {
            return ProductStatus.valueOf(value);
        } catch (IllegalArgumentException error) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }
}
