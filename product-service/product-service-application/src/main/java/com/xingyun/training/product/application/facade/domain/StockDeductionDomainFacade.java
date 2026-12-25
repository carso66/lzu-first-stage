package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.product.StockDeduction;
import java.util.Optional;

/** 一笔库存请求的持久化能力。 */
public interface StockDeductionDomainFacade {
    Optional<StockDeduction> findForUpdate(String deductRequestId);
    void save(StockDeduction deduction);
    void markRestored(String deductRequestId);
}
