package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 类目查询门面实现。
 */
@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    private final CategoryDomainFacade categoryDomainFacade;

    public CategoryQueryFacadeImpl(CategoryDomainFacade categoryDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
    }

    @Override
    public List<CategoryResponse> tree() {
        // O(N)：一次 findAll + 一次按 parentId 分组挂 children
        List<CategoryResponse> nodes = categoryDomainFacade.findAll().stream()
                .map(CategoryConverter.INSTANCE::toResponse)
                .toList();
        Map<Long, List<CategoryResponse>> byParent = nodes.stream()
                .collect(Collectors.groupingBy(node -> node.getParentId() == null ? 0L : node.getParentId()));
        for (CategoryResponse node : nodes) {
            node.setChildren(byParent.getOrDefault(node.getId(), List.of()));
        }
        return byParent.getOrDefault(0L, List.of());
    }
}
