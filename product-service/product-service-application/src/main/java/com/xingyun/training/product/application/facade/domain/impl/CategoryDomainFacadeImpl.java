package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.springframework.stereotype.Service;

import java.util.List;
/**
 * 类目领域门面实现，协调仓储查询、查重与保存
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
        boolean exists = categoryRepository.existsSiblingName(
                category.getParentId(), category.getName(), null);

        // 重名立即拒绝，不继续调用保存方法
        if (exists) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }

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

}