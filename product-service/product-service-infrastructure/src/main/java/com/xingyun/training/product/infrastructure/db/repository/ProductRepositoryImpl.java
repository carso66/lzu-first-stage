package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 商品仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;

    public ProductRepositoryImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(productMapper.selectById(id)).map(ProductPOConverter.INSTANCE::toDomain);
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
        List<Product> list = result.getRecords().stream().map(ProductPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }

    @Override
    public Product save(Product product) {
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        productMapper.insert(po);
        product.setId(po.getId());
        product.setCreatedAt(po.getCreatedAt());
        product.setUpdatedAt(po.getUpdatedAt());
        product.setVersion(po.getVersion());
        return product;
    }

    @Override
    public void updateStatus(Long id, ProductStatus status) {
        ProductPO po = new ProductPO();
        po.setId(id);
        po.setStatus(status.name());
        po.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(po);
    }
}
