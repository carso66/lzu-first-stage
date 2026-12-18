package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SkuRepositoryImpl implements SkuRepository {
    private final SkuMapper mapper;

    public SkuRepositoryImpl(SkuMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    @Override
    public Sku save(Sku sku) {
        long now = System.currentTimeMillis();
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        mapper.insert(po);
        sku.setId(po.getId());
        sku.setCreatedAt(now);
        sku.setUpdatedAt(now);
        sku.setVersion(0);
        return sku;
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        return mapper.deductStock(skuId, quantity, System.currentTimeMillis()) == 1;
    }

    @Override
    public List<Sku> findByProductId(Long productId) {
        return mapper.selectList(new QueryWrapper<SkuPO>().eq("product_id", productId).orderByAsc("id"))
                .stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }
}
