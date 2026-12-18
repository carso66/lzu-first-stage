package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ProductRepositoryImpl implements ProductRepository {
    private final ProductMapper mapper;

    public ProductRepositoryImpl(ProductMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(ProductPOConverter.INSTANCE::toDomain);
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        QueryWrapper<ProductPO> query = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            query.like("name", keyword);
        }
        if (status != null) {
            query.eq("status", status.name());
        }
        if (categoryId != null) {
            query.eq("category_id", categoryId);
        }
        query.orderByDesc("id");
        Page<ProductPO> result = mapper.selectPage(new Page<>(page, size), query);
        List<Product> products = result.getRecords().stream()
                .map(ProductPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(products, result.getTotal(), page, size);
    }

    @Override
    public Product save(Product product) {
        long now = System.currentTimeMillis();
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        mapper.insert(po);
        product.setId(po.getId());
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        product.setVersion(0);
        return product;
    }

    @Override
    public void updateStatus(Long id, ProductStatus status) {
        ProductPO po = new ProductPO();
        po.setId(id);
        po.setStatus(status.name());
        po.setUpdatedAt(System.currentTimeMillis());
        mapper.updateById(po);
    }

    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        return mapper.selectList(new QueryWrapper<ProductPO>().eq("category_id", categoryId))
                .stream().map(ProductPOConverter.INSTANCE::toDomain).toList();
    }
}
