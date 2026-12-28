package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.product.StockDeduction;
import java.util.Optional;

/** 持久化库存请求及其状态。 */
public interface StockDeductionRepository {
    Optional<StockDeduction> findForUpdate(String deductRequestId);
    void save(StockDeduction deduction);
    boolean markRestored(String deductRequestId);
}
