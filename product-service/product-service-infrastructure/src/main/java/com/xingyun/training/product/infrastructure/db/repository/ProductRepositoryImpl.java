package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 商品仓储实现。
 */
@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private static final int INITIAL_VERSION = 0;

    private static final ProductPOConverter CONVERTER =
            ProductPOConverter.INSTANCE;

    private final ProductMapper mapper;

    /**
     * 构造器注入。
     */
    public ProductRepositoryImpl(ProductMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 新增商品。
     */
    @Override
    public Product save(Product product) {

        if (product == null || product.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        ProductPO po = CONVERTER.toPO(product);

        long now = System.currentTimeMillis();

        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);

        mapper.insert(po);

        product.setId(po.getId());
        product.setCreatedAt(po.getCreatedAt());
        product.setUpdatedAt(po.getUpdatedAt());
        product.setVersion(po.getVersion());

        return product;
    }

    /**
     * 根据主键查询商品。
     */
    @Override
    public Optional<Product> findById(Long id) {

        return Optional.ofNullable(mapper.selectById(id))
                .map(CONVERTER::toDomain);
    }

    @Override
    public boolean isOnShelfForDeduction(Long id) {
        // 只保护商品上下架状态。库存本身仍由 SKU 的单条条件 UPDATE 保证不超卖。
        LambdaQueryWrapper<ProductPO> query = new LambdaQueryWrapper<>();
        query.select(ProductPO::getStatus).eq(ProductPO::getId, id).last("FOR UPDATE");
        ProductPO product = mapper.selectOne(query);
        return product != null && ProductStatus.ON.name().equals(product.getStatus());
    }

    /**
     * 商品分页查询，支持关键字、状态和类目筛选。
     */
    @Override
    public PageResult<Product> page(
            int page,
            int size,
            String keyword,
            ProductStatus status,
            Long categoryId) {

        LambdaQueryWrapper<ProductPO> query =
                new LambdaQueryWrapper<>();

        query.like(
                keyword != null && !keyword.isBlank(),
                ProductPO::getName,
                keyword
        );

        query.eq(
                status != null,
                ProductPO::getStatus,
                CONVERTER.fromStatus(status)
        );

        query.eq(
                categoryId != null,
                ProductPO::getCategoryId,
                categoryId
        );

        query.orderByDesc(ProductPO::getId);

        Page<ProductPO> result =
                mapper.selectPage(new Page<>(page, size), query);

        List<Product> list = result.getRecords()
                .stream()
                .map(CONVERTER::toDomain)
                .toList();

        return PageResult.of(
                list,
                result.getTotal(),
                page,
                size
        );
    }

    /**
     * 修改商品上下架状态。
     */
    @Override
    public void updateStatus(Long id, ProductStatus status) {

        if (status == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        ProductPO patch = new ProductPO();

        patch.setId(id);
        patch.setStatus(CONVERTER.fromStatus(status));
        patch.setUpdatedAt(System.currentTimeMillis());

        mapper.updateById(patch);
    }
}
