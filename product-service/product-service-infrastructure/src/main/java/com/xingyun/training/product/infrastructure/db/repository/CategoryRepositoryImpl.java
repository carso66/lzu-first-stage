package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.infrastructure.db.converter.CategoryPOConverter;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * 类目仓储实现。
 *
 * @author 令小刚
 * @date 2026-12-16
 */
@Repository
public class CategoryRepositoryImpl implements CategoryRepository {
    private final CategoryMapper categoryMapper;

    public CategoryRepositoryImpl(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public Optional<Category> findById(Long id) {


        CategoryPO po = categoryMapper.selectById(id);


        return Optional.ofNullable(po)
                .map(CategoryPOConverter.INSTANCE::toDomain);
    }

    @Override
    public Category save(Category category) {

        // 转成 PO
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);

        // 检查编号
        if (po == null || po.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 设置时间和初始版本
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);

        // 真正执行数据库插入
        categoryMapper.insert(po);

        category.setId(po.getId());
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());

        // 让返回的领域对象包含数据库生成或本次确定的信息
        return category;
    }


    /**
     * 一次性查询全部类目，返回平铺的领域对象列表。
     *
     *
     * @return 全部类目，无数据时返回空列表
     */
    @Override
    public List<Category> findAll() {

        // 不添加筛选条件，一次性读取全部记录；此处不按照结点逐个查库
        List<CategoryPO> records = categoryMapper.selectList(null);  // null 表示没有查询条件，不是返回空数据

        // 将数据库对象转换为领域对象，不向应用层暴露 PO
        return records.stream()
                .map(CategoryPOConverter.INSTANCE::toDomain)
                .toList();
    }

    @Override
    public void update(Long id, Consumer<Category> consumer) {
        throw new UnsupportedOperationException("类目局部更新尚未实现");
    }


    /**
     * 检查同一父类目下是否存在同名类目。
     *
     * @param parentId 父类目编号，顶级使用 0
     * @param name 已经规范化的类目名称
     * @param excludeId 要排除的类目编号，新增时传 null
     * @return 存在同名记录返回 true，否则返回 false
     */
    @Override
    public boolean existsSiblingName(Long parentId,
                                     String name,
                                     Long excludeId) {
        // 同时限定父编号和名称，只检查同级重名
        LambdaQueryWrapper<CategoryPO> query =
                new LambdaQueryWrapper<>();

        query.eq(CategoryPO::getParentId, parentId);
        query.eq(CategoryPO::getName, name);

        // 修改时排除当前记录，新增时不添加这个条件
        if (excludeId != null) {
            query.ne(CategoryPO::getId, excludeId);
        }

        // 查询匹配记录数，大于 0 表示已经存在
        return categoryMapper.selectCount(query) > 0;
    }
}
