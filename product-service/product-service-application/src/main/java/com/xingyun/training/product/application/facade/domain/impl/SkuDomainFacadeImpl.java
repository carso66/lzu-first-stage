package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import org.springframework.stereotype.Service;

/**
 * <p> @description SKU 领域门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class SkuDomainFacadeImpl implements SkuDomainFacade {

    private final SkuRepository skuRepository;

    public SkuDomainFacadeImpl(SkuRepository skuRepository) {
        this.skuRepository = skuRepository;
    }

    @Override
    public Sku getById(Long id) {
        return skuRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        skuRepository.findById(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
        boolean deducted = skuRepository.deductStock(skuId, quantity);
        if (!deducted) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }
}
