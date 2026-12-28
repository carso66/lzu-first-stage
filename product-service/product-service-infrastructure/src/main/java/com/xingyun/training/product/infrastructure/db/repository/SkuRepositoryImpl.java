package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** 读取规格，并在数据库里用一条条件更新扣减库存。 */
@Repository
@RequiredArgsConstructor
public class SkuRepositoryImpl implements SkuRepository {
    private final SkuMapper mapper;

    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    @Override
    public List<Sku> findByProductId(Long productId) {
        return findByProductIds(List.of(productId));
    }

    /** 按一批商品 ID 一次读取规格，供分页结果组装。 */
    @Override
    public List<Sku> findByProductIds(List<Long> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        return mapper.selectList(new LambdaQueryWrapper<SkuPO>()
                        .in(SkuPO::getProductId, productIds)
                        .orderByAsc(SkuPO::getId))
                .stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }

    /** 新增规格并回填主键，发布用例用这个主键返回结果。 */
    @Override
    public Sku save(Sku sku) {
        if (sku == null || sku.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (mapper.insert(po) != 1 || po.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        sku.setId(po.getId());
        sku.setCreatedAt(now);
        sku.setUpdatedAt(now);
        sku.setVersion(po.getVersion());
        return sku;
    }

    /** 与商品一起保存在发布用例的事务内。 */
    @Override
    public void saveAll(List<Sku> skus) {
        skus.forEach(this::save);
    }

    /** 让数据库同时判断库存和启用状态，避免并发请求先查后扣。 */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        if (quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        var update = new LambdaUpdateWrapper<SkuPO>()
                .eq(SkuPO::getId, skuId)
                .eq(SkuPO::getStatus, CommonStatus.ENABLED.getCode())
                .ge(SkuPO::getStock, quantity)
                .setSql("stock = stock - {0}", quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis());
        return mapper.update(null, update) == 1;
    }
}
