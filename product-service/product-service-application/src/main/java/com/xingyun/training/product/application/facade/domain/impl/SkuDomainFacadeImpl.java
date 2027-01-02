package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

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
        return skuRepository.findByIdWithProductName(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        Sku sku = skuRepository.findByIdWithProductName(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
        if (sku.getStatus() == null || sku.getStatus() != 1) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        boolean deducted = skuRepository.deductStock(skuId, quantity);
        if (!deducted) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }

    @Override
    public boolean deductStock(Long skuId, int quantity, SkuDeductRecord record) {
        boolean deducted = deductStock(skuId, quantity);
        if (record != null) {
            skuRepository.saveDeductRecord(record);
        }
        return deducted;
    }

    @Override
    public Optional<SkuDeductRecord> findDeductRecord(String deductRequestId) {
        return skuRepository.findByDeductRequestId(deductRequestId);
    }

    @Override
    public boolean restoreStock(Long skuId, int quantity) {
        if (!skuRepository.restoreStock(skuId, quantity)) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        return true;
    }

    @Override
    public boolean restoreStock(Long skuId, int quantity, SkuDeductRecord record) {
        int rows = skuRepository.updateRecordStatus(record.getDeductRequestId(),
                SkuDeductRecord.STATUS_DEDUCTED, SkuDeductRecord.STATUS_RESTORED);
        if (rows == 0) {
            return true;
        }
        if (!skuRepository.restoreStock(skuId, quantity)) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        return true;
    }
}
