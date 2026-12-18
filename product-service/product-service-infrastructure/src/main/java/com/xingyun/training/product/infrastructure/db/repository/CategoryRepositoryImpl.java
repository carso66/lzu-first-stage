package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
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
 * @date : 2026-12-16
 **/
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private static final int INITIAL_VERSION = 0;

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
        List<CategoryPO> list = categoryMapper.selectList(new LambdaQueryWrapper<CategoryPO>()
                .orderByAsc(CategoryPO::getSort)
                .orderByAsc(CategoryPO::getId));
        return list.stream().map(CategoryPOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public Category save(Category category) {
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        long now = System.currentTimeMillis();
        po.setId(null);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);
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
                .eq(CategoryPO::getParentId, parentId == null ? 0L : parentId)
                .eq(CategoryPO::getName, name);
        if (excludeId != null) {
            wrapper.ne(CategoryPO::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        return count != null && count > 0;
    }
}
