package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.SkuConverter;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.facade.query.SkuQueryFacade;
import com.xingyun.training.product.client.response.SkuResponse;
import org.springframework.stereotype.Service;

/**
 * SKU 查询门面实现。
 */
@Service
public class SkuQueryFacadeImpl implements SkuQueryFacade {

    private final SkuDomainFacade skuDomainFacade;

    public SkuQueryFacadeImpl(SkuDomainFacade skuDomainFacade) {
        this.skuDomainFacade = skuDomainFacade;
    }

    @Override
    public SkuResponse getSku(Long skuId) {
        return SkuConverter.INSTANCE.toResponse(skuDomainFacade.getById(skuId));
    }
}
