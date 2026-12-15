package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * <p> @description SKU 仓储实现：扣库存用条件更新（影响行数判定），不先查后改；
 * <p> 自减通过 LambdaUpdateWrapper#setDecrBy 表达，禁止手写 SQL 片段。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class SkuRepositoryImpl implements SkuRepository {

    /** 可售状态码 */
    private static final int ON_SALE_CODE = CommonStatusEnum.ENABLED.getCode();

    private final SkuMapper skuMapper;

    public SkuRepositoryImpl(SkuMapper skuMapper) {
        this.skuMapper = skuMapper;
    }

    /**
     * 按 id 查询 SKU。
     */
    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(skuMapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    /**
     * 条件更新扣减库存：原子校验 stock >= quantity，返回影响行数是否大于 0。
     */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        LambdaUpdateWrapper<SkuPO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.setDecrBy(SkuPO::getStock, quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis())
                .eq(SkuPO::getId, skuId)
                .ge(SkuPO::getStock, quantity)
                .eq(SkuPO::getStatus, ON_SALE_CODE);
        return skuMapper.update(null, wrapper) > 0;
    }
}
