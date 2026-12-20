package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import org.springframework.stereotype.Service;

/**
 * 完整详情只读编排，登录拦截仍由后续 HTTP 入口沿用现有机制，不附加卖家专属权限。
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
}
