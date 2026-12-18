package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 类目仓储实现，负责单表持久化、同级排重及局部字段更新。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private static final String UK_CATEGORY_PARENT_NAME = "uk_category_parent_name";

    private final CategoryMapper categoryMapper;

    /** 构造注入类目 Mapper。 */
    public CategoryRepositoryImpl(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    /** 按主键查询类目。 */
    @Override
    public Optional<Category> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(categoryMapper.selectById(id))
                .map(CategoryPOConverter.INSTANCE::toDomain);
    }

    /** 查询全部类目，按排序值和主键升序排列。 */
    @Override
    public List<Category> findAll() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CategoryPO>()
                        .orderByAsc(CategoryPO::getSort)
                        .orderByAsc(CategoryPO::getId))
                .stream()
                .map(CategoryPOConverter.INSTANCE::toDomain)
                .toList();
    }

    /** 在事务内按主键升序加锁查询全部类目，用于并发修改父链时防成环复核。 */
    @Override
    public List<Category> findAllForUpdate() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CategoryPO>()
                        .orderByAsc(CategoryPO::getId)
                        .last("FOR UPDATE"))
                .stream()
                .map(CategoryPOConverter.INSTANCE::toDomain)
                .toList();
    }

    /** 新增类目并回填主键与审计字段，同级重名时抛出 4002。 */
    @Override
    public Category save(Category category) {
        if (category == null || category.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        try {
            categoryMapper.insert(po);
        } catch (DuplicateKeyException ex) {
            throw toDuplicateException(ex);
        }
        category.setId(po.getId());
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());
        return category;
    }

    /** 根据变更回调执行字段比对与局部更新，并发冲突抛 409，同级重名抛 4002。 */
    @Override
    public void update(Long id, Consumer<Category> changes) {
        if (id == null || changes == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Category before = findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
        Category after = CategoryPOConverter.INSTANCE.toDomain(CategoryPOConverter.INSTANCE.toPO(before));
        changes.accept(after);

        CategoryPO diff = buildChangedPO(id, before, after);
        if (diff == null) {
            return;
        }
        applyVersionedUpdate(diff, before.getVersion());
    }

    /** 检查同一父类目下是否存在同名类目，修改时可通过 excludeId 排除自身。 */
    @Override
    public boolean existsSiblingName(Long parentId, String name, Long excludeId) {
        if (parentId == null || name == null) {
            return false;
        }
        LambdaQueryWrapper<CategoryPO> wrapper = new LambdaQueryWrapper<CategoryPO>()
                .eq(CategoryPO::getParentId, parentId)
                .eq(CategoryPO::getName, name);
        if (excludeId != null) {
            wrapper.ne(CategoryPO::getId, excludeId);
        }
        return categoryMapper.selectCount(wrapper) > 0;
    }

    private CategoryPO buildChangedPO(Long id, Category before, Category after) {
        CategoryPO po = new CategoryPO();
        po.setId(id);
        boolean changed = false;
        if (!Objects.equals(before.getParentId(), after.getParentId())) {
            po.setParentId(after.getParentId());
            changed = true;
        }
        if (!Objects.equals(before.getName(), after.getName())) {
            po.setName(after.getName());
            changed = true;
        }
        if (!Objects.equals(before.getLevel(), after.getLevel())) {
            po.setLevel(after.getLevel());
            changed = true;
        }
        if (!Objects.equals(before.getSort(), after.getSort())) {
            po.setSort(after.getSort());
            changed = true;
        }
        if (!Objects.equals(before.getStatus(), after.getStatus())) {
            po.setStatus(after.getStatus() == null ? null : after.getStatus().getCode());
            changed = true;
        }
        return changed ? po : null;
    }

    private void applyVersionedUpdate(CategoryPO diff, Integer expectedVersion) {
        diff.setUpdatedAt(System.currentTimeMillis());
        LambdaUpdateWrapper<CategoryPO> condition = new LambdaUpdateWrapper<CategoryPO>()
                .eq(CategoryPO::getId, diff.getId());
        if (expectedVersion != null) {
            condition.eq(CategoryPO::getVersion, expectedVersion)
                    .setSql("version = version + 1");
        }
        int updated;
        try {
            updated = categoryMapper.update(diff, condition);
        } catch (DuplicateKeyException ex) {
            throw toDuplicateException(ex);
        }
        if (updated == 0) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
    }

    private BizException toDuplicateException(DuplicateKeyException ex) {
        Throwable current = ex;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains(UK_CATEGORY_PARENT_NAME)) {
                return new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
            }
            Throwable next = current.getCause();
            current = next == current ? null : next;
        }
        return new BizException(ProductServiceErrorCode.CONFLICT);
    }
}
