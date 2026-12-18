package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/** 读写商品表，规格由 SKU 仓储单独读写。 */
@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepository {
    private final ProductMapper mapper;

    /** 按 ID 读取商品详情所需的主记录。 */
    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(ProductPOConverter.INSTANCE::toDomain);
    }

    /** 上下架和扣库存通过这一行锁协调，调用方在写事务内使用。 */
    @Override
    public Optional<Product> findByIdForUpdate(Long id) {
        ProductPO po = mapper.selectOne(new LambdaQueryWrapper<ProductPO>()
                .eq(ProductPO::getId, id)
                .last("FOR UPDATE"));
        return Optional.ofNullable(po).map(ProductPOConverter.INSTANCE::toDomain);
    }

    /** 先过滤再分页，按商品 ID 倒序返回结果。 */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        var query = new LambdaQueryWrapper<ProductPO>()
                .like(StringUtils.hasText(keyword), ProductPO::getName, keyword)
                .eq(status != null, ProductPO::getStatus, status == null ? null : status.name())
                .eq(categoryId != null, ProductPO::getCategoryId, categoryId)
                .orderByDesc(ProductPO::getId);
        var result = mapper.selectPage(new Page<>(page, size), query);
        var products = result.getRecords().stream().map(ProductPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(products, result.getTotal(), page, size);
    }

    /** 插入新商品，将数据库生成的 ID 写回给发布流程。 */
    @Override
    public Product save(Product product) {
        if (product == null || product.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (mapper.insert(po) != 1 || po.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        product.setId(po.getId());
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        product.setVersion(po.getVersion());
        return product;
    }

    /** 在副本上执行修改，再逐列比对，避免把无关字段的旧值写回。 */
    @Override
    public void update(Long id, Consumer<Product> changes) {
        Product before = findById(id).orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        Product edited = ProductPOConverter.INSTANCE.toDomain(ProductPOConverter.INSTANCE.toPO(before));
        changes.accept(edited);

        boolean nameChanged = !Objects.equals(before.getName(), edited.getName());
        boolean categoryChanged = !Objects.equals(before.getCategoryId(), edited.getCategoryId());
        boolean statusChanged = before.getStatus() != edited.getStatus();
        boolean attributesChanged = !Objects.equals(before.getAttributes(), edited.getAttributes());
        if (!nameChanged && !categoryChanged && !statusChanged && !attributesChanged) {
            return;
        }
        ProductPO after = ProductPOConverter.INSTANCE.toPO(edited);
        var patch = new LambdaUpdateWrapper<ProductPO>()
                .eq(ProductPO::getId, id)
                .set(nameChanged, ProductPO::getName, after.getName())
                .set(categoryChanged, ProductPO::getCategoryId, after.getCategoryId())
                .set(statusChanged, ProductPO::getStatus, after.getStatus())
                .set(attributesChanged, ProductPO::getAttributes, after.getAttributes())
                .set(ProductPO::getUpdatedAt, System.currentTimeMillis());
        if (mapper.update(null, patch) == 0) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
    }
}
