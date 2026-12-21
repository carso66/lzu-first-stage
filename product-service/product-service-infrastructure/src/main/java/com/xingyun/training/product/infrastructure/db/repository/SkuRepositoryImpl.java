package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Optional;

/**
 * 商品聚合内 SKU 的单表持久化端口，不独立编排商品生命周期或跨服务事务。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Repository
public class SkuRepositoryImpl implements SkuRepository {
    /** SKU 单表数据访问入口。 */
    private final SkuMapper skuMapper;

    /** 构造注入，不引入平行的 SKU 领域门面。 */
    public SkuRepositoryImpl(SkuMapper skuMapper) {
        this.skuMapper = skuMapper;
    }

    /** 查询不存在时保留 empty，交由用例区分业务错误。 */
    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(skuMapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    /** 一次读取指定商品的全部规格，含禁用和零库存，按编号升序返回。 */
    @Override
    public List<Sku> findByProductId(Long productId) {
        if (productId == null || productId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        LambdaQueryWrapper<SkuPO> query = new LambdaQueryWrapper<>();
        query.eq(SkuPO::getProductId, productId).orderByAsc(SkuPO::getId);
        return skuMapper.selectList(query).stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }

    /**
     * 本页商品的规格用一条IN查询读取，不在Java里循环逐商品查库。
     * 先完整检查成员，避免非法编号被过滤后返回看似完整的部分结果。
     */
    @Override
    public List<Sku> findByProductIds(Collection<Long> productIds) {
        if (productIds == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (Long id : productIds) {
            if (id == null || id <= 0) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            ids.add(id);
        }
        // 不能对空集合省略IN条件后查询，否则会把全表规格都读出来。
        if (ids.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<SkuPO> query = new LambdaQueryWrapper<>();
        query.in(SkuPO::getProductId, ids)
                .orderByAsc(SkuPO::getProductId, SkuPO::getId);
        return skuMapper.selectList(query).stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }

    /** 仅新增，必须先有真实商品主键；成功后才回填规格编号及元数据。 */
    @Override
    public Sku save(Sku sku) {
        if (sku == null || sku.getId() != null || sku.getProductId() == null || sku.getProductId() <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (skuMapper.insert(po) != 1 || po.getId() == null || po.getId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        sku.setId(po.getId());
        sku.setCreatedAt(po.getCreatedAt());
        sku.setUpdatedAt(po.getUpdatedAt());
        sku.setVersion(po.getVersion());
        return sku;
    }

    /**
     * 实现已有仓储契约的原子条件语句，不做“先读再减”的内存更新。
     * 零行返回 false；不存在/不可售/不足的业务区分留给后续内部 SKU 用例。
     * 商品上架状态及其与下架的锁协调不在本单表方法中，尚未形成库存接口。
     */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        if (skuId == null || skuId <= 0 || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        LambdaUpdateWrapper<SkuPO> update = new LambdaUpdateWrapper<>();
        update.eq(SkuPO::getId, skuId)
                .eq(SkuPO::getStatus, CommonStatus.ENABLED.getCode())
                .ge(SkuPO::getStock, quantity)
                // SQL 片段固定，quantity 通过 MyBatis-Plus 占位符绑定，不拼接外部输入。
                .setSql("stock = stock - {0}", quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis());
        return skuMapper.update(null, update) == 1;
    }
}
