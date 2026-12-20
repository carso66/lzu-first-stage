package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

/** 类目领域门面，统一处理类目查询和持久化。 */
@Service
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    private final CategoryRepository categoryRepository;

    public CategoryDomainFacadeImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public Category create(Category category) {
        return categoryRepository.save(category);
    }

    @Override
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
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
        categoryRepository.update(id, consumer);
    }
}
