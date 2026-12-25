package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description SKU 仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SkuRepository {
    Optional<Sku> findById(Long id);

    List<Sku> listByProductId(Long productId);

    List<Sku> listByProductIds(List<Long> productIds);

    Sku save(Sku sku);

    boolean deductStock(Long skuId, int quantity);

    boolean restoreStock(Long skuId, int quantity);

    void saveDeductRecord(SkuDeductRecord record);

    Optional<SkuDeductRecord> findByDeductRequestId(String deductRequestId);

    int updateRecordStatus(String deductRequestId, String fromStatus, String toStatus);
}
