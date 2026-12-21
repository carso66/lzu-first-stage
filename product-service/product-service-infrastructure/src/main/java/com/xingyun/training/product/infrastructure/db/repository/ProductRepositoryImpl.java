package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.converter.SkuPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p> @description 商品仓储实现：Product 聚合（SPU + SKU）读写。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private static final int INITIAL_VERSION = 0;

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;

    public ProductRepositoryImpl(ProductMapper productMapper, SkuMapper skuMapper) {
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
    }

    @Override
    public Optional<Product> findById(Long id) {
        ProductPO po = productMapper.selectById(id);
        if (po == null) {
            return Optional.empty();
        }
        Product product = ProductPOConverter.INSTANCE.toDomain(po);
        product.setSkus(loadSkus(List.of(product.getId())).getOrDefault(product.getId(), List.of()));
        return Optional.of(product);
    }

    @Override
    public Optional<Product> findBySkuId(Long skuId) {
        SkuPO skuPO = skuMapper.selectById(skuId);
        if (skuPO == null) {
            return Optional.empty();
        }
        ProductPO po = productMapper.selectById(skuPO.getProductId());
        if (po == null) {
            return Optional.empty();
        }
        Product product = ProductPOConverter.INSTANCE.toDomain(po);
        product.setSkus(loadSkus(List.of(product.getId())).getOrDefault(product.getId(), List.of()));
        return Optional.of(product);
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        LambdaQueryWrapper<ProductPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(ProductPO::getName, keyword);
        }
        if (status != null) {
            wrapper.eq(ProductPO::getStatus, status.name());
        }
        if (categoryId != null) {
            wrapper.eq(ProductPO::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(ProductPO::getId);

        Page<ProductPO> result = productMapper.selectPage(new Page<>(page, size), wrapper);
        List<ProductPO> records = result.getRecords();
        List<Long> productIds = records.stream().map(ProductPO::getId).toList();
        Map<Long, List<Sku>> skusByProduct = loadSkus(productIds);

        List<Product> products = records.stream().map(po -> {
            Product product = ProductPOConverter.INSTANCE.toDomain(po);
            product.setSkus(skusByProduct.getOrDefault(product.getId(), List.of()));
            return product;
        }).toList();

        return PageResult.of(products, result.getTotal(), page, size);
    }

    @Override
    public Product save(Product product) {
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        long now = System.currentTimeMillis();
        po.setId(null);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);
        productMapper.insert(po);
        product.setId(po.getId());
        product.setCreatedAt(po.getCreatedAt());
        product.setUpdatedAt(po.getUpdatedAt());
        product.setVersion(po.getVersion());

        if (product.getSkus() != null) {
            for (Sku sku : product.getSkus()) {
                SkuPO skuPO = SkuPOConverter.INSTANCE.toPO(sku);
                skuPO.setId(null);
                skuPO.setProductId(po.getId());
                skuPO.setCreatedAt(now);
                skuPO.setUpdatedAt(now);
                skuPO.setVersion(INITIAL_VERSION);
                skuMapper.insert(skuPO);
                sku.setId(skuPO.getId());
                sku.setProductId(po.getId());
                sku.setCreatedAt(skuPO.getCreatedAt());
                sku.setUpdatedAt(skuPO.getUpdatedAt());
                sku.setVersion(skuPO.getVersion());
            }
        }
        return product;
    }

    @Override
    public void updateStatus(Long id, ProductStatus status) {
        if (status == null) {
            return;
        }
        productMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ProductPO>()
                .eq(ProductPO::getId, id)
                .set(ProductPO::getStatus, status.name())
                .set(ProductPO::getUpdatedAt, System.currentTimeMillis()));
    }

    /** 按商品 id 批量查询 SKU 并按 productId 分组。 */
    private Map<Long, List<Sku>> loadSkus(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        List<SkuPO> skuPOs = skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                .in(SkuPO::getProductId, productIds)
                .orderByAsc(SkuPO::getId));
        return skuPOs.stream()
                .map(SkuPOConverter.INSTANCE::toDomain)
                .collect(Collectors.groupingBy(Sku::getProductId));
    }
}
