package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

/** 提供类目查询、重名校验及保存能力。 */
@Service
@RequiredArgsConstructor
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {
    private final CategoryRepository repository;

    @Override
    public Category getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    @Override
    public List<Category> findAll() { return repository.findAll(); }

    @Override
    public Category save(Category category) { return repository.save(category); }

    @Override
    public void update(Long id, Consumer<Category> changes) { repository.update(id, changes); }

    @Override
    public void checkSiblingName(Long parentId, String name, Long excludeId) {
        CategoryDomainService.checkSiblingName(parentId, name, excludeId, repository);
    }
}
