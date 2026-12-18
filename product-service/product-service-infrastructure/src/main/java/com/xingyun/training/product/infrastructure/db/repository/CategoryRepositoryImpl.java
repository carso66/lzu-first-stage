package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CategoryRepositoryImpl implements CategoryRepository {
    private final CategoryMapper mapper;

    public CategoryRepositoryImpl(CategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(CategoryPOConverter.INSTANCE::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return mapper.selectList(new QueryWrapper<CategoryPO>().orderByAsc("sort", "id"))
                .stream().map(CategoryPOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public Category save(Category category) {
        long now = System.currentTimeMillis();
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        mapper.insert(po);
        category.setId(po.getId());
        category.setCreatedAt(now);
        category.setUpdatedAt(now);
        category.setVersion(0);
        return category;
    }

    @Override
    public void update(Category category) {
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        po.setUpdatedAt(System.currentTimeMillis());
        mapper.updateById(po);
    }

    @Override
    public boolean existsSiblingName(Long parentId, String name, Long excludeId) {
        QueryWrapper<CategoryPO> query = new QueryWrapper<CategoryPO>()
                .eq("parent_id", parentId).eq("name", name);
        if (excludeId != null) {
            query.ne("id", excludeId);
        }
        return mapper.selectCount(query) > 0;
    }
}
