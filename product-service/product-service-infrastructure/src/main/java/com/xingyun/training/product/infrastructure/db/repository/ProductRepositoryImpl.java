package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * <p> @description 商品仓储实现：聚合根与聚合内 SKU 同事务落库，读取时一并装配 SKU。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;

    public ProductRepositoryImpl(ProductMapper productMapper, SkuMapper skuMapper) {
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
    }

    /**
     * 按 id 查询商品聚合并装配全部 SKU（固定 2 次 SQL）。
     */
    @Override
    public Optional<Product> findById(Long id) {
        ProductPO po = productMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        Product product = ProductPOConverter.INSTANCE.toDomain(po);
        product.setSkus(listSkus(id));
        return Optional.of(product);
    }

    /**
     * 分页查询商品；列表不装配 SKU（详情才需要）。
     */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, String status, Long categoryId) {
        LambdaQueryWrapper<ProductPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(ProductPO::getName, keyword);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(ProductPO::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(ProductPO::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(ProductPO::getId);
        Page<ProductPO> result = productMapper.selectPage(new Page<>(page, size), wrapper);
        List<Product> list = result.getRecords().stream()
                .map(ProductPOConverter.INSTANCE::toDomain)
                .toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }

    /**
     * 新增商品聚合：先落 SPU，再批量落 SKU，并回填主键。
     */
    @Override
    public Product save(Product product) {
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        productMapper.insert(po);
        product.setId(po.getId());
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        product.setVersion(po.getVersion());
        product.setSkus(saveSkus(po.getId(), product.getSkus(), now));
        return product;
    }

    /**
     * 只更新售卖状态（单字段更新，禁止整对象覆盖）。
     */
    @Override
    public void updateStatus(Long id, String status) {
        ProductPO po = new ProductPO();
        po.setId(id);
        po.setStatus(status);
        po.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(po);
    }

    /**
     * 查询商品下全部 SKU。
     */
    private List<Sku> listSkus(Long productId) {
        List<SkuPO> rows = skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                .eq(SkuPO::getProductId, productId)
                .orderByAsc(SkuPO::getId));
        List<Sku> skus = new ArrayList<>(rows.size());
        for (SkuPO row : rows) {
            skus.add(SkuPOConverter.INSTANCE.toDomain(row));
        }
        return skus;
    }

    /**
     * 批量写入 SKU 并回填主键与审计字段。
     */
    private List<Sku> saveSkus(Long productId, List<Sku> skus, long now) {
        if (skus == null || skus.isEmpty()) {
            return List.of();
        }
        List<Sku> saved = new ArrayList<>(skus.size());
        for (Sku sku : skus) {
            sku.setProductId(productId);
            SkuPO skuPo = SkuPOConverter.INSTANCE.toPO(sku);
            if (skuPo == null || skuPo.getId() != null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            skuPo.setCreatedAt(now);
            skuPo.setUpdatedAt(now);
            skuPo.setVersion(BaseEntity.INITIAL_VERSION);
            skuMapper.insert(skuPo);
            sku.setId(skuPo.getId());
            sku.setCreatedAt(now);
            sku.setUpdatedAt(now);
            sku.setVersion(skuPo.getVersion());
            saved.add(sku);
        }
        return saved;
    }
}
