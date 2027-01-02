package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuDeductRecordPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuDeductRecordMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description SKU 仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class SkuRepositoryImpl implements SkuRepository {

    private final SkuMapper skuMapper;
    private final SkuDeductRecordMapper skuDeductRecordMapper;
    private final ProductMapper productMapper;

    public SkuRepositoryImpl(SkuMapper skuMapper, SkuDeductRecordMapper skuDeductRecordMapper,
                             ProductMapper productMapper) {
        this.skuMapper = skuMapper;
        this.skuDeductRecordMapper = skuDeductRecordMapper;
        this.productMapper = productMapper;
    }

    @Override
    public Optional<Sku> findById(Long id) {
        return Optional.ofNullable(skuMapper.selectById(id)).map(SkuPOConverter.INSTANCE::toDomain);
    }

    @Override
    public Optional<Sku> findByIdWithProductName(Long id) {
        SkuPO po = skuMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        Sku sku = SkuPOConverter.INSTANCE.toDomain(po);
        if (sku.getProductId() != null) {
            ProductPO product = productMapper.selectById(sku.getProductId());
            if (product != null) {
                sku.setProductName(product.getName());
            }
            // 内部 getSku 返回「可售状态」：仅当所属商品已上架(ON) 且 SKU 启用(status=1) 才为 1。
            // 商品下架/草稿（product.status != ON）时置 0，交易侧据此拒绝下单。
            if (product == null || !ProductStatus.ON.name().equals(product.getStatus())) {
                sku.setStatus(0);
            }
        }
        return Optional.of(sku);
    }

    @Override
    public List<Sku> listByProductId(Long productId) {
        return skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                        .eq(SkuPO::getProductId, productId))
                .stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public List<Sku> listByProductIds(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        return skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                        .in(SkuPO::getProductId, productIds))
                .stream().map(SkuPOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public Sku save(Sku sku) {
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        skuMapper.insert(po);
        sku.setId(po.getId());
        sku.setCreatedAt(po.getCreatedAt());
        sku.setUpdatedAt(po.getUpdatedAt());
        sku.setVersion(po.getVersion());
        return sku;
    }

    @Override
    public boolean deductStock(Long skuId, int quantity) {
        // UPDATE sku SET stock = stock - #{quantity}, updated_at = #{now}
        // WHERE id = #{skuId} AND stock >= #{quantity} AND status = 1
        int rows = skuMapper.update(null, new LambdaUpdateWrapper<SkuPO>()
                .setSql("stock = stock - {0}", quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis())
                .eq(SkuPO::getId, skuId)
                .ge(SkuPO::getStock, quantity)
                .eq(SkuPO::getStatus, 1));
        return rows > 0;
    }

    @Override
    public boolean restoreStock(Long skuId, int quantity) {
        // UPDATE sku SET stock = stock + #{quantity}, updated_at = #{now} WHERE id = #{skuId}
        int rows = skuMapper.update(null, new LambdaUpdateWrapper<SkuPO>()
                .setSql("stock = stock + {0}", quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis())
                .eq(SkuPO::getId, skuId));
        return rows > 0;
    }

    @Override
    public void saveDeductRecord(SkuDeductRecord record) {
        SkuDeductRecordPO po = toDeductRecordPO(record);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        skuDeductRecordMapper.insert(po);
        record.setId(po.getId());
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
    }

    @Override
    public Optional<SkuDeductRecord> findByDeductRequestId(String deductRequestId) {
        SkuDeductRecordPO po = skuDeductRecordMapper.selectOne(
                new LambdaQueryWrapper<SkuDeductRecordPO>()
                        .eq(SkuDeductRecordPO::getDeductRequestId, deductRequestId));
        return Optional.ofNullable(po).map(this::toDeductRecord);
    }

    @Override
    public int updateRecordStatus(String deductRequestId, String fromStatus, String toStatus) {
        return skuDeductRecordMapper.update(null, new LambdaUpdateWrapper<SkuDeductRecordPO>()
                .set(SkuDeductRecordPO::getStatus, toStatus)
                .set(SkuDeductRecordPO::getUpdatedAt, System.currentTimeMillis())
                .eq(SkuDeductRecordPO::getDeductRequestId, deductRequestId)
                .eq(SkuDeductRecordPO::getStatus, fromStatus));
    }

    private SkuDeductRecordPO toDeductRecordPO(SkuDeductRecord record) {
        SkuDeductRecordPO po = new SkuDeductRecordPO();
        po.setDeductRequestId(record.getDeductRequestId());
        po.setSkuId(record.getSkuId());
        po.setQuantity(record.getQuantity());
        po.setBuyerId(record.getBuyerId());
        po.setAccountId(record.getAccountId());
        po.setStatus(record.getStatus());
        po.setCreatedAt(record.getCreatedAt());
        po.setUpdatedAt(record.getUpdatedAt());
        return po;
    }

    private SkuDeductRecord toDeductRecord(SkuDeductRecordPO po) {
        SkuDeductRecord record = new SkuDeductRecord();
        record.setId(po.getId());
        record.setDeductRequestId(po.getDeductRequestId());
        record.setSkuId(po.getSkuId());
        record.setQuantity(po.getQuantity());
        record.setBuyerId(po.getBuyerId());
        record.setAccountId(po.getAccountId());
        record.setStatus(po.getStatus());
        record.setCreatedAt(po.getCreatedAt());
        record.setUpdatedAt(po.getUpdatedAt());
        return record;
    }
}
