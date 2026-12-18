package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 提供规格查询、保存和库存扣减能力。 */
@Service
@RequiredArgsConstructor
public class SkuDomainFacadeImpl implements SkuDomainFacade {
    private final SkuRepository repository;

    @Override
    public Sku getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new BizException(ErrorCode.SKU_NOT_FOUND));
    }

    @Override
    public List<Sku> listByProductId(Long productId) { return repository.findByProductId(productId); }

    @Override
    public List<Sku> listByProductIds(List<Long> productIds) { return repository.findByProductIds(productIds); }

    @Override
    public void saveAll(List<Sku> skus) { repository.saveAll(skus); }

    @Override
    public boolean deductStock(Long skuId, int quantity) { return repository.deductStock(skuId, quantity); }
}
