package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;
/**
 * 类目领域门面实现，协调仓储查询、查重、保存与差异更新
 */
@Service
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    /** 仅依赖仓储接口，不直接操作 Mapper */
    private final CategoryRepository categoryRepository;

    /** 通过构造方法注入仓储 */
    public CategoryDomainFacadeImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** 将空查询结果转换成“类目不存在”异常*/
    @Override
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new BizException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    /** 同级名称未被使用时，保存新类目。 */
    @Override
    public Category create(Category category) {

        // 新增对象不能为空，也不应该已经带有数据库编号
        if (category == null || category.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 新增时不排除任何已有记录
        assertSiblingNameAvailable(category.getParentId(), category.getName(), null);

        return categoryRepository.save(category);
    }

    /**
     * 查询全部类目，返回平铺列表
     *
     * @return 类目领域对象列表
     */
    @Override
    public List<Category> findAll() {
        // 通过仓储接口读取数据，不直接访问 Mapper
        return categoryRepository.findAll();
    }

    /** 新增和修改复用相同的同级查重规则，修改时允许保留自己的名称。 */
    @Override
    public void assertSiblingNameAvailable(Long parentId, String name, Long excludeId) {
        if (categoryRepository.existsSiblingName(parentId, name, excludeId)) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    /** 不将 PO 或 Mapper 泄露到 Cmd，也不在此新开独立事务。 */
    @Override
    public void update(Long id, Consumer<Category> consumer) {
        categoryRepository.update(id, consumer);
    }

}
