package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * 类目仓储实现。
 */
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private static final int INITIAL_VERSION = 0;

    private static final CategoryPOConverter CONVERTER =
            CategoryPOConverter.INSTANCE;

    private final CategoryMapper mapper;

    /**
     * 构造器注入。
     */
    public CategoryRepositoryImpl(CategoryMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 新增类目并回填主键、时间和版本号。
     */
    @Override
    public Category save(Category category) {

        if (category == null || category.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        CategoryPO po = CONVERTER.toPO(category);

        long now = System.currentTimeMillis();

        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);

        mapper.insert(po);

        category.setId(po.getId());
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());

        return category;
    }

    /**
     * 根据主键查询类目。
     */
    @Override
    public Optional<Category> findById(Long id) {

        return Optional.ofNullable(mapper.selectById(id))
                .map(CONVERTER::toDomain);
    }

    /**
     * 一次查询全部类目，按照排序值和 ID 排列。
     */
    @Override
    public List<Category> findAll() {

        LambdaQueryWrapper<CategoryPO> query =
                new LambdaQueryWrapper<>();

        query.orderByAsc(CategoryPO::getSort);
        query.orderByAsc(CategoryPO::getId);

        return mapper.selectList(query)
                .stream()
                .map(CONVERTER::toDomain)
                .toList();
    }

    /**
     * 检查同级类目是否重名。
     * 修改时需要排除当前类目自身。
     */
    @Override
    public boolean existsSiblingName(
            Long parentId,
            String name,
            Long excludeId) {

        LambdaQueryWrapper<CategoryPO> query =
                new LambdaQueryWrapper<>();

        query.eq(
                CategoryPO::getParentId,
                parentId == null ? 0L : parentId
        );

        query.eq(CategoryPO::getName, name);

        query.ne(
                excludeId != null,
                CategoryPO::getId,
                excludeId
        );

        return mapper.exists(query);
    }

    /**
     * 在类目副本上执行修改，只更新发生变化的非空字段。
     */
    @Override
    public void update(Long id, Consumer<Category> consumer) {

        Category before = findById(id)
                .orElseThrow(() ->
                        new BizException(ErrorCode.CATEGORY_NOT_FOUND));

//        转一圈深拷贝 若直接before==after那就二者指向同一个对象
        Category after =
                CONVERTER.toDomain(CONVERTER.toPO(before));

        consumer.accept(after);

        CategoryPO patch = new CategoryPO();

        boolean changed = false;

        if (after.getName() != null
                && !Objects.equals(
                before.getName(), after.getName())) {

            patch.setName(after.getName());
            changed = true;
        }

        if (after.getParentId() != null
                && !Objects.equals(
                before.getParentId(), after.getParentId())) {

            patch.setParentId(after.getParentId());
            changed = true;
        }

        if (after.getLevel() != null
                && !Objects.equals(
                before.getLevel(), after.getLevel())) {

            patch.setLevel(after.getLevel());
            changed = true;
        }

        if (after.getSort() != null
                && !Objects.equals(
                before.getSort(), after.getSort())) {

            patch.setSort(after.getSort());
            changed = true;
        }

        if (after.getStatus() != null
                && !Objects.equals(
                before.getStatus(), after.getStatus())) {

            patch.setStatus(
                    CONVERTER.fromStatus(after.getStatus()));

            changed = true;
        }

        if (!changed) {
            return;
        }

        patch.setId(id);
        patch.setUpdatedAt(System.currentTimeMillis());

        mapper.updateById(patch);
    }
}