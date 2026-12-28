package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;

@Service
public class SkuDomainFacadeImpl implements SkuDomainFacade {

    private final SkuRepository skuRepository;

    public SkuDomainFacadeImpl(SkuRepository skuRepository) {
        this.skuRepository = skuRepository;
    }

    @Override
    public Sku getById(Long skuId) {
        return skuRepository.findById(skuId)
                .orElseThrow(() -> new BizException(ErrorCode.SKU_NOT_FOUND));
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        ProductDomainService.validateDeductQuantity(quantity);
        // 命令层先用 getById 区分不存在的 SKU，扣减是否成功以数据库条件更新为准。
        return skuRepository.deductStock(skuId, quantity);
    }

    @Override
    public void restoreStock(Long skuId, int quantity) {
        ProductDomainService.validateDeductQuantity(quantity);
        if (!skuRepository.restoreStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_RESTORE_OVERFLOW);
        }
    }
}
