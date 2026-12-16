package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * <p> @description SKU 仓储实现：含条件更新扣库存。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class SkuRepositoryImpl implements SkuRepository {

    private static final int INITIAL_VERSION = 0;

    private final SkuMapper skuMapper;

    public SkuRepositoryImpl(SkuMapper skuMapper) {
        this.skuMapper = skuMapper;
    }

    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(skuMapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    @Override
    public Sku save(Sku sku) {
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        long now = System.currentTimeMillis();
        po.setId(null);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);
        skuMapper.insert(po);
        sku.setId(po.getId());
        sku.setCreatedAt(po.getCreatedAt());
        sku.setUpdatedAt(po.getUpdatedAt());
        sku.setVersion(po.getVersion());
        return sku;
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        return skuMapper.deductStock(skuId, quantity, System.currentTimeMillis()) > 0;
    }
}
