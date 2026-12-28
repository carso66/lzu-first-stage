package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.StockDeductionStatus;
import com.xingyun.training.product.domain.model.product.StockDeduction;
import com.xingyun.training.product.domain.repository.StockDeductionRepository;
import com.xingyun.training.product.infrastructure.db.converter.StockDeductionPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.StockDeductionPO;
import com.xingyun.training.product.infrastructure.db.mapper.StockDeductionMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import java.util.Optional;

/** 库存请求单表持久化，事务由命令门面控制。 */
@Repository
public class StockDeductionRepositoryImpl implements StockDeductionRepository {
    private final StockDeductionMapper mapper;

    public StockDeductionRepositoryImpl(StockDeductionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<StockDeduction> findForUpdate(String deductRequestId) {
        var query = new LambdaQueryWrapper<StockDeductionPO>()
                .eq(StockDeductionPO::getDeductRequestId, deductRequestId).last("FOR UPDATE");
        return Optional.ofNullable(mapper.selectOne(query))
                .map(StockDeductionPOConverter.INSTANCE::toDomain);
    }

    @Override
    public void save(StockDeduction deduction) {
        try {
            mapper.insert(StockDeductionPOConverter.INSTANCE.toPO(deduction));
        } catch (DuplicateKeyException exception) {
            // 不同商品抢用同一编号时，交给外层事务回滚本次库存变动。
            throw new BizException(ErrorCode.STOCK_REQUEST_CONFLICT);
        }
    }

    @Override
    public boolean markRestored(String deductRequestId) {
        var update = new LambdaUpdateWrapper<StockDeductionPO>()
                .eq(StockDeductionPO::getDeductRequestId, deductRequestId)
                .eq(StockDeductionPO::getStatus, StockDeductionStatus.DEDUCTED.name())
                .set(StockDeductionPO::getStatus, StockDeductionStatus.RESTORED.name())
                .set(StockDeductionPO::getUpdatedAt, System.currentTimeMillis());
        return mapper.update(null, update) == 1;
    }
}
