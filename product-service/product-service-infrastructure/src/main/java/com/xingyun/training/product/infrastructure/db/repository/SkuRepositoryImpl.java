package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * SKU 仓储实现。
 */
@Repository
public class SkuRepositoryImpl implements SkuRepository {

    private static final int INITIAL_VERSION = 0;

    private static final SkuPOConverter CONVERTER =
            SkuPOConverter.INSTANCE;

    private final SkuMapper mapper;

    /**
     * 构造器注入。
     */
    public SkuRepositoryImpl(SkuMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 新增 SKU。
     */
    @Override
    public Sku save(Sku sku) {

        if (sku == null || sku.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        SkuPO po = CONVERTER.toPO(sku);

        long now = System.currentTimeMillis();

        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);

        mapper.insert(po);

        sku.setId(po.getId());
        sku.setCreatedAt(po.getCreatedAt());
        sku.setUpdatedAt(po.getUpdatedAt());
        sku.setVersion(po.getVersion());

        return sku;
    }

    /**
     * 根据主键查询 SKU。
     */
    @Override
    public Optional<Sku> findById(Long id) {

        return Optional.ofNullable(mapper.selectById(id))
                .map(CONVERTER::toDomain);
    }

    /**
     * 按照商品 ID 列表批量查询 SKU。
     */
    @Override
    public List<Sku> listByProductIds(List<Long> productIds) {

        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }

        LambdaQueryWrapper<SkuPO> query =
                new LambdaQueryWrapper<>();

        query.in(SkuPO::getProductId, productIds);

        query.orderByAsc(SkuPO::getId);

        return mapper.selectList(query)
                .stream()
                .map(CONVERTER::toDomain)
                .toList();
    }

    /**
     * 原子扣减库存。
     * 校验 SKU 状态和剩余库存。
     */
    @Override
    public boolean deductStock(Long skuId, int quantity) {

        if (quantity < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        LambdaUpdateWrapper<SkuPO> update =
                new LambdaUpdateWrapper<>();

        update.eq(SkuPO::getId, skuId);

        update.eq(
                SkuPO::getStatus,
                CommonStatus.ENABLED.getCode()
        );

        update.ge(SkuPO::getStock, quantity);

        update.setDecrBy(SkuPO::getStock, quantity);

        update.set(
                SkuPO::getUpdatedAt,
                System.currentTimeMillis()
        );

        return mapper.update(null, update) == 1;
    }

    @Override
    public boolean restoreStock(Long skuId, int quantity) {
        if (quantity < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        var update = new LambdaUpdateWrapper<SkuPO>()
                .eq(SkuPO::getId, skuId)
                .le(SkuPO::getStock, Integer.MAX_VALUE - quantity)
                .setIncrBy(SkuPO::getStock, quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis());
        return mapper.update(null, update) == 1;
    }
}
