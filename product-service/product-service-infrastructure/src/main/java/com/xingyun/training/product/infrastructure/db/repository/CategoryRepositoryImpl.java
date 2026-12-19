package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * <p> @description 类目仓储实现，支持仅更新差异字段。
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
    public void update(Category category, Set<String> changedFields) {
        if (category == null || category.getId() == null || changedFields == null || changedFields.isEmpty()) {
            return;
        }
        LambdaUpdateWrapper<CategoryPO> wrapper = new LambdaUpdateWrapper<CategoryPO>()
                .eq(CategoryPO::getId, category.getId());
        for (String field : changedFields) {
            switch (field) {
                case "name" -> wrapper.set(CategoryPO::getName, category.getName());
                case "parentId" -> wrapper.set(CategoryPO::getParentId, category.getParentId());
                case "level" -> wrapper.set(CategoryPO::getLevel, category.getLevel());
                case "sort" -> wrapper.set(CategoryPO::getSort, category.getSort());
                case "status" -> wrapper.set(CategoryPO::getStatus,
                        category.getStatus() == null ? null : category.getStatus().getCode());
                default -> throw new IllegalArgumentException("unsupported category field: " + field);
            }
        }
        wrapper.set(CategoryPO::getUpdatedAt, System.currentTimeMillis());
        categoryMapper.update(null, wrapper);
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

    @Override
    public boolean existsByParentId(Long parentId) {
        Long count = categoryMapper.selectCount(new LambdaQueryWrapper<CategoryPO>()
                .eq(CategoryPO::getParentId, parentId));
        return count != null && count > 0;
    }
}
