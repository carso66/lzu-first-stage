package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.StockDeductionDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.product.StockDeduction;
import com.xingyun.training.product.domain.repository.StockDeductionRepository;
import org.springframework.stereotype.Service;
import java.util.Optional;

/** 将库存请求状态的持久化结果转换为业务结果。 */
@Service
public class StockDeductionDomainFacadeImpl implements StockDeductionDomainFacade {
    private final StockDeductionRepository repository;

    public StockDeductionDomainFacadeImpl(StockDeductionRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<StockDeduction> findForUpdate(String deductRequestId) {
        return repository.findForUpdate(deductRequestId);
    }

    @Override
    public void save(StockDeduction deduction) {
        repository.save(deduction);
    }

    @Override
    public void markRestored(String deductRequestId) {
        if (!repository.markRestored(deductRequestId)) {
            throw new BizException(ErrorCode.STOCK_REQUEST_CONFLICT);
        }
    }
}
