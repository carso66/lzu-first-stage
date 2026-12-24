package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p> @description 商品仓储实现，管理 SPU 与 SKU 的聚合持久化、分页回填及条件扣库存。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;

    /** 构造注入商品与 SKU Mapper。 */
    public ProductRepositoryImpl(ProductMapper productMapper, SkuMapper skuMapper) {
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
    }

    /** 按主键加载完整商品聚合及其全部 SKU。 */
    @Override
    public Optional<Product> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        ProductPO productPO = productMapper.selectById(id);
        if (productPO == null) {
            return Optional.empty();
        }
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                        .eq(SkuPO::getProductId, id)
                        .orderByAsc(SkuPO::getId))
                .stream()
                .map(SkuPOConverter.INSTANCE::toDomain)
                .toList();
        Product product = ProductPOConverter.INSTANCE.toDomain(productPO);
        product.setSkus(skus);
        return Optional.of(product);
    }

    /** 分页查询商品并按当页商品 ID 批量回填 SKU，空页保留总数。 */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatusEnum status, Long categoryId) {
        LambdaQueryWrapper<ProductPO> wrapper = buildPageWrapper(keyword, status, categoryId);
        Page<ProductPO> result = productMapper.selectPage(new Page<>(page, size), wrapper);
        List<ProductPO> records = result.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.of(List.of(), result.getTotal(), page, size);
        }
        List<Long> productIds = records.stream().map(ProductPO::getId).toList();
        Map<Long, List<Sku>> skusByProductId = loadSkusByProductIds(productIds);
        List<Product> products = records.stream()
                .map(po -> toProductWithSkus(po, skusByProductId))
                .toList();
        return PageResult.of(products, result.getTotal(), page, size);
    }

    /** 新增商品聚合及全部 SKU，并回填商品和 SKU 主键及审计字段。 */
    @Override
    public Product save(Product product) {
        if (product == null || product.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        ProductPO productPO = ProductPOConverter.INSTANCE.toPO(product);
        if (productPO.getStatus() == null) {
            productPO.setStatus(ProductStatusEnum.DRAFT.name());
            product.setStatus(ProductStatusEnum.DRAFT);
        }
        productPO.setCreatedAt(now);
        productPO.setUpdatedAt(now);
        productPO.setVersion(BaseEntity.INITIAL_VERSION);
        productMapper.insert(productPO);

        product.setId(productPO.getId());
        product.setCreatedAt(productPO.getCreatedAt());
        product.setUpdatedAt(productPO.getUpdatedAt());
        product.setVersion(productPO.getVersion());

        saveSkus(product.getSkus(), productPO.getId(), now);
        return product;
    }

    /** 按规格主键查找所属商品聚合并加载其全部 SKU。 */
    @Override
    public Optional<Product> findBySkuId(Long skuId) {
        if (skuId == null) {
            return Optional.empty();
        }
        SkuPO skuPO = skuMapper.selectById(skuId);
        if (skuPO == null || skuPO.getProductId() == null) {
            return Optional.empty();
        }
        return findById(skuPO.getProductId());
    }

    /** 锁定所属商品复核上架状态后，原子扣减启用且余量充足的 SKU 库存。 */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        if (skuId == null || quantity <= 0) {
            return false;
        }
        SkuPO skuPO = skuMapper.selectById(skuId);
        if (skuPO == null || skuPO.getProductId() == null) {
            return false;
        }
        ProductPO productPO = productMapper.selectOne(new LambdaQueryWrapper<ProductPO>()
                .eq(ProductPO::getId, skuPO.getProductId())
                .last("FOR UPDATE"));
        if (productPO == null || !ProductStatusEnum.ON.name().equals(productPO.getStatus())) {
            return false;
        }
        SkuPO changes = new SkuPO();
        changes.setUpdatedAt(System.currentTimeMillis());
        int updated = skuMapper.update(changes, new LambdaUpdateWrapper<SkuPO>()
                .eq(SkuPO::getId, skuId)
                .eq(SkuPO::getStatus, CommonStatusEnum.ENABLED.getCode())
                .ge(SkuPO::getStock, quantity)
                .setSql("stock = stock - " + quantity));
        return updated > 0;
    }

    /** 原子增加库存，允许向禁用规格回补并防止超出整数上限。 */
    @Override
    public boolean restoreStock(Long skuId, int quantity) {
        if (skuId == null || quantity <= 0) {
            return false;
        }
        return skuMapper.update(null, new LambdaUpdateWrapper<SkuPO>()
                .eq(SkuPO::getId, skuId)
                .le(SkuPO::getStock, Integer.MAX_VALUE - quantity)
                .set(SkuPO::getUpdatedAt, System.currentTimeMillis())
                .setSql("stock = stock + {0}", quantity)) == 1;
    }

    /** 仅更新商品状态及更新时间。 */
    @Override
    public void updateStatus(Long id, ProductStatusEnum status) {
        if (id == null || status == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        ProductPO changes = new ProductPO();
        changes.setId(id);
        changes.setStatus(status.name());
        changes.setUpdatedAt(System.currentTimeMillis());
        int updated = productMapper.updateById(changes);
        if (updated == 0) {
            throw new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND);
        }
    }

    private LambdaQueryWrapper<ProductPO> buildPageWrapper(String keyword, ProductStatusEnum status, Long categoryId) {
        LambdaQueryWrapper<ProductPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(ProductPO::getName, keyword.trim());
        }
        if (status != null) {
            wrapper.eq(ProductPO::getStatus, status.name());
        }
        if (categoryId != null) {
            wrapper.eq(ProductPO::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(ProductPO::getId);
        return wrapper;
    }

    private Map<Long, List<Sku>> loadSkusByProductIds(List<Long> productIds) {
        return skuMapper.selectList(new LambdaQueryWrapper<SkuPO>()
                        .in(SkuPO::getProductId, productIds)
                        .orderByAsc(SkuPO::getId))
                .stream()
                .map(SkuPOConverter.INSTANCE::toDomain)
                .collect(Collectors.groupingBy(Sku::getProductId));
    }

    private Product toProductWithSkus(ProductPO po, Map<Long, List<Sku>> skusByProductId) {
        Product product = ProductPOConverter.INSTANCE.toDomain(po);
        product.setSkus(skusByProductId.getOrDefault(po.getId(), List.of()));
        return product;
    }

    private void saveSkus(List<Sku> skus, Long productId, long now) {
        if (skus == null || skus.isEmpty()) {
            return;
        }
        for (Sku sku : skus) {
            if (sku == null || sku.getId() != null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            sku.setProductId(productId);
            if (sku.getStatus() == null) {
                sku.setStatus(CommonStatusEnum.ENABLED);
            }
            SkuPO skuPO = SkuPOConverter.INSTANCE.toPO(sku);
            skuPO.setCreatedAt(now);
            skuPO.setUpdatedAt(now);
            skuPO.setVersion(BaseEntity.INITIAL_VERSION);
            skuMapper.insert(skuPO);
            sku.setId(skuPO.getId());
            sku.setCreatedAt(skuPO.getCreatedAt());
            sku.setUpdatedAt(skuPO.getUpdatedAt());
            sku.setVersion(skuPO.getVersion());
        }
    }
}
