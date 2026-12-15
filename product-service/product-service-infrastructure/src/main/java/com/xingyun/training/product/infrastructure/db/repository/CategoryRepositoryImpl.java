package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.converter.CategoryAttributePOConverter;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryAttributeMapper;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p> @description 类目仓储实现：类目与「类目-属性关系」同属一个聚合，由本类统一读写（D20）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    /** 启用状态码 */
    private static final int ENABLED_CODE = CommonStatusEnum.ENABLED.getCode();

    private final CategoryMapper categoryMapper;
    private final CategoryAttributeMapper categoryAttributeMapper;

    public CategoryRepositoryImpl(CategoryMapper categoryMapper, CategoryAttributeMapper categoryAttributeMapper) {
        this.categoryMapper = categoryMapper;
        this.categoryAttributeMapper = categoryAttributeMapper;
    }

    /**
     * 按 id 查询类目（不加载属性关系）。
     */
    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(categoryMapper.selectById(id)).map(CategoryPOConverter.INSTANCE::toDomain);
    }

    /**
     * 查询全部有效类目，按 sort、id 升序（树组装用，固定 1 次 SQL）。
     */
    @Override
    public List<Category> findAll() {
        List<CategoryPO> rows = categoryMapper.selectList(new LambdaQueryWrapper<CategoryPO>()
                .eq(CategoryPO::getStatus, ENABLED_CODE)
                .orderByAsc(CategoryPO::getSort)
                .orderByAsc(CategoryPO::getId));
        return rows.stream().map(CategoryPOConverter.INSTANCE::toDomain).toList();
    }

    /**
     * 新增类目并回填主键与审计字段。
     */
    @Override
    public Category save(Category category) {
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        categoryMapper.insert(po);
        category.setId(po.getId());
        category.setCreatedAt(now);
        category.setUpdatedAt(now);
        category.setVersion(po.getVersion());
        return category;
    }

    /**
     * 局部更新：先取 before，深拷贝 after 交给 consumer，再逐字段 diff，只写发生变化的列。
     */
    @Override
    public void update(Long id, Consumer<Category> consumer) {
        Category before = findById(id).orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
        Category after = CategoryPOConverter.INSTANCE.toDomain(CategoryPOConverter.INSTANCE.toPO(before));
        consumer.accept(after);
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
            po.setStatus(after.getStatus());
            changed = true;
        }
        if (!changed) {
            return;
        }
        po.setUpdatedAt(System.currentTimeMillis());
        categoryMapper.updateById(po);
    }

    /**
     * 同级是否已存在同名类目；excludeId 用于修改时排除自身。
     */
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

    /**
     * 查询类目已挂载的属性关系。
     */
    @Override
    public List<CategoryAttribute> findAttributes(Long categoryId) {
        List<CategoryAttributePO> rows = categoryAttributeMapper.selectList(
                new LambdaQueryWrapper<CategoryAttributePO>()
                        .eq(CategoryAttributePO::getCategoryId, categoryId)
                        .orderByAsc(CategoryAttributePO::getSort));
        return rows.stream().map(CategoryAttributePOConverter.INSTANCE::toDomain).toList();
    }

    /**
     * 批量新增或更新属性关系；已存在的按 attributeId 更新必填与排序，不重复插入。
     */
    @Override
    public void saveAttributes(List<CategoryAttribute> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return;
        }
        Long categoryId = attributes.get(0).getCategoryId();
        Map<Long, CategoryAttributePO> existing = categoryAttributeMapper.selectList(
                        new LambdaQueryWrapper<CategoryAttributePO>()
                                .eq(CategoryAttributePO::getCategoryId, categoryId))
                .stream()
                .collect(Collectors.toMap(CategoryAttributePO::getAttributeId, Function.identity(), (a, b) -> a));
        long now = System.currentTimeMillis();
        for (CategoryAttribute attribute : attributes) {
            CategoryAttributePO po = CategoryAttributePOConverter.INSTANCE.toPO(attribute);
            CategoryAttributePO before = existing.get(attribute.getAttributeId());
            if (before == null) {
                po.setCategoryId(categoryId);
                po.setCreatedAt(now);
                po.setUpdatedAt(now);
                po.setVersion(BaseEntity.INITIAL_VERSION);
                categoryAttributeMapper.insert(po);
            } else {
                CategoryAttributePO update = new CategoryAttributePO();
                update.setId(before.getId());
                update.setRequiredFlag(po.getRequiredFlag());
                update.setSort(po.getSort());
                update.setUpdatedAt(now);
                categoryAttributeMapper.updateById(update);
            }
        }
    }

    /**
     * 批量解绑：覆盖保存时把差集里的属性关系删除。
     */
    @Override
    public void removeAttributes(Long categoryId, Collection<Long> attributeIds) {
        if (attributeIds == null || attributeIds.isEmpty()) {
            return;
        }
        categoryAttributeMapper.delete(new LambdaQueryWrapper<CategoryAttributePO>()
                .eq(CategoryAttributePO::getCategoryId, categoryId)
                .in(CategoryAttributePO::getAttributeId, attributeIds));
    }
}
