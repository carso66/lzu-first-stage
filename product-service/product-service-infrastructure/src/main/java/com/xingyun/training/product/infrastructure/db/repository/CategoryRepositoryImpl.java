package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 类目仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private final CategoryMapper categoryMapper;

    public CategoryRepositoryImpl(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(categoryMapper.selectById(id)).map(CategoryPOConverter.INSTANCE::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return categoryMapper.selectList(null).stream().map(CategoryPOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public Category save(Category category) {
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        categoryMapper.insert(po);
        category.setId(po.getId());
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());
        return category;
    }

    @Override
    public void update(Category category) {
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        po.setUpdatedAt(System.currentTimeMillis());
        categoryMapper.updateById(po);
    }

    @Override
    public boolean existsSiblingName(Long parentId, String name, Long excludeId) {
        LambdaQueryWrapper<CategoryPO> wrapper = new LambdaQueryWrapper<CategoryPO>()
                .eq(CategoryPO::getParentId, parentId)
                .eq(CategoryPO::getName, name);
        if (excludeId != null) {
            wrapper.ne(CategoryPO::getId, excludeId);
        }
        return categoryMapper.selectCount(wrapper) > 0;
    }
}
