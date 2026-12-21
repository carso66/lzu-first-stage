package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.infrastructure.db.converter.ProductPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Optional;

/**
 * 商品主表仓储，不跨表、不保存 SKU、不访问远程身份；事务由外层 Cmd 管理。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Repository
public class ProductRepositoryImpl implements ProductRepository {
    /** 单表数据访问入口。 */
    private final ProductMapper productMapper;

    /** 构造注入 Mapper，转换器继续使用静态 INSTANCE。 */
    public ProductRepositoryImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    /** 不存在返回 empty；这里返回主表快照，SKU 由领域门面补齐。 */
    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(productMapper.selectById(id)).map(ProductPOConverter.INSTANCE::toDomain);
    }

    /**
     * 复用调用方可写事务执行单表FOR UPDATE；不创建仓储短事务，避免返回时锁已经释放。
     * 无事务/只读事务是内部编排错误，在访问Mapper前拒绝；URL及其他输入不能提供SQL后缀。
     */
    @Override
    public Optional<Product> findByIdForUpdate(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        // 后缀是固定SQL，id由Wrapper参数绑定；Mapper继续保持空接口，不跨表JOIN。
        LambdaQueryWrapper<ProductPO> query = new LambdaQueryWrapper<ProductPO>()
                .eq(ProductPO::getId, id).last("FOR UPDATE");
        return Optional.ofNullable(productMapper.selectOne(query)).map(ProductPOConverter.INSTANCE::toDomain);
    }

    /**
     * 数据库分页、关键词/状态/直接类目组合筛选、编号倒序，不查关联表。
     * 上限显式校验而非依赖分页插件截断；不存在的正类目编号自然无匹配。
     */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        if (page < 1 || size < 1 || size > PageConstants.MAX_SIZE
                || (categoryId != null && categoryId <= 0)) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        LambdaQueryWrapper<ProductPO> query = new LambdaQueryWrapper<>();
        query.like(normalizedKeyword != null && !normalizedKeyword.isBlank(),
                        ProductPO::getName, normalizedKeyword)
                .eq(status != null, ProductPO::getStatus, status == null ? null : status.name())
                .eq(categoryId != null, ProductPO::getCategoryId, categoryId)
                .orderByDesc(ProductPO::getId);
        Page<ProductPO> result = productMapper.selectPage(new Page<>(page, size), query);
        List<Product> products = result.getRecords().stream().map(ProductPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(products, result.getTotal(), page, size);
    }

    /** 仅新增主表；插入与生成主键均成功后，才向原对象回填元数据。 */
    @Override
    public Product save(Product product) {
        if (product == null || product.getId() != null
                || product.getSellerId() == null || product.getSellerId() <= 0
                || product.getCategoryId() == null || product.getCategoryId() <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (productMapper.insert(po) != 1 || po.getId() == null || po.getId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        product.setId(po.getId());
        product.setCreatedAt(po.getCreatedAt());
        product.setUpdatedAt(po.getUpdatedAt());
        product.setVersion(po.getVersion());
        return product;
    }

    /**
     * 只更新状态与更新时间，不能覆盖归属、属性或创建时间。
     * 此处不决定重复上下架或状态机语义，后续用例须先做身份、归属及状态校验。
     */
    @Override
    public void updateStatus(Long id, ProductStatus status) {
        if (id == null || id <= 0 || status == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductPO patch = new ProductPO();
        patch.setId(id);
        patch.setStatus(status.name());
        patch.setUpdatedAt(System.currentTimeMillis());
        if (productMapper.updateById(patch) == 0) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
    }
}
