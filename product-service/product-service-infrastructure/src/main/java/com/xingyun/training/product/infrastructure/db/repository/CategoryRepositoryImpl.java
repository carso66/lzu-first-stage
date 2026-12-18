package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * 读写类目表，在数据库记录与领域对象之间做转换。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
//将仓储实现类交给 Spring 容器管理
@Repository
//生成包含必要成员变量的构造方法
@RequiredArgsConstructor
public class CategoryRepositoryImpl implements CategoryRepository {

    /** 执行类目表的查询、插入和更新。 */
    private final CategoryMapper categoryMapper;

    /**
     * 按 ID 查一条类目，并把查到的记录转成领域对象。
     *
     * @param id 类目 ID
     * @return 查到的类目，查不到时返回 Optional.empty()
     */
    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(categoryMapper.selectById(id))
                .map(CategoryPOConverter.INSTANCE::toDomain);
    }

    /**
     * 一次查出所有类目，先按排序值，再按 ID 从小到大排列。
     *
     * @return 按序排列的类目，表中没有记录时返回空列表
     */
    @Override
    public List<Category> findAll() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CategoryPO>()/*查询条件构造器*/
                        .orderByAsc(CategoryPO::getSort)
                        .orderByAsc(CategoryPO::getId))
                .stream()
                .map(CategoryPOConverter.INSTANCE::toDomain)
                .toList();
    }

    /**
     * 插入一条新类目，并把数据库生成的 ID 写回传入的类目对象。
     *
     * @param category 尚未分配 ID 的类目
     * @return 已带有 ID、创建时间、更新时间和初始版本的类目
     */
    @Override
    public Category save(Category category) {
        if (category == null || category.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        //执行数据库插入
        if (categoryMapper.insert(po) != 1 || po.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        //将属性回填到领域对象
        category.setId(po.getId());
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());
        return category;
    }

    /**
     * 先读出原记录，让 changes 修改副本，再只把改过的字段写回数据库。
     * 如果业务字段都没变，直接结束，更新时间也保持原值。
     *
     * @param id 要修改的类目 ID
     * @param changes 要对类目副本执行的修改
     */
    @Override
    public void update(Long id, Consumer<Category> changes) {
        CategoryPO before = categoryMapper.selectById(id);
        if (before == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        Category edited = CategoryPOConverter.INSTANCE.toDomain(before);
        changes.accept(edited);
        CategoryPO after = CategoryPOConverter.INSTANCE.toPO(edited);

        //  生成差异更新对象，这个对象只装要更新的字段。空着的属性不会被 MyBatis-Plus 写进 UPDATE。
        CategoryPO patch = new CategoryPO();
        patch.setParentId(changedValue(before.getParentId(), after.getParentId()));
        patch.setName(changedValue(before.getName(), after.getName()));
        patch.setLevel(changedValue(before.getLevel(), after.getLevel()));
        patch.setSort(changedValue(before.getSort(), after.getSort()));
        patch.setStatus(changedValue(before.getStatus(), after.getStatus()));
        if (patch.getParentId() == null && patch.getName() == null && patch.getLevel() == null
                && patch.getSort() == null && patch.getStatus() == null) {
            return;
        }

        patch.setId(id);
        patch.setUpdatedAt(System.currentTimeMillis());
        if (categoryMapper.updateById(patch) == 0) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    /**
     * 检查同一个父类目下是否已经有这个名字。
     * 修改已有类目时，排除它自己的 ID。
     *
     * @param parentId 父类目 ID，根类目使用 0
     * @param name 要检查的类目名称
     * @param excludeId 修改时传当前类目 ID，新增时传 null
     * @return 同级已经有其他类目使用该名称时返回 true
     */
    @Override
    public boolean existsSiblingName(Long parentId, String name, Long excludeId) {
        return categoryMapper.exists(new LambdaQueryWrapper<CategoryPO>()
                .eq(CategoryPO::getParentId, parentId)
                .eq(CategoryPO::getName, name)
                .ne(excludeId != null, CategoryPO::getId, excludeId));
    }

    /**
     * 字段没变时返回空，表示跳过该字段。类目的这些业务字段有值时不能改为空。
     */
    private static <T> T changedValue(T before, T after) {
        if (Objects.equals(before, after)) {
            return null;
        }
        if (after == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目字段不能改为空");
        }
        return after;
    }
}
