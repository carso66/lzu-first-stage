package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

/**
 * <p> @description 类目领域门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    private final CategoryRepository categoryRepository;

    public CategoryDomainFacadeImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public Category create(Category category) {
        if (category.getParentId() == null || category.getParentId() == 0) {
            category.setParentId(0L);
            category.setLevel(1);
        } else {
            Category parent = categoryRepository.findById(category.getParentId())
                    .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
            if (parent.getStatus() != CommonStatus.ENABLED) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
            }
            category.setLevel(parent.getLevel() + 1);
        }
        if (categoryRepository.existsSiblingName(category.getParentId(), category.getName(), null)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }
        return categoryRepository.save(category);
    }

    @Override
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
    }

    @Override
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    @Override
    public boolean existsSiblingName(Long parentId, String name, Long excludeId) {
        return categoryRepository.existsSiblingName(parentId, name, excludeId);
    }

    @Override
    public void update(Long id, Consumer<Category> consumer) {
        Category category = getById(id);
        consumer.accept(category);
        categoryRepository.update(category);
    }
}
