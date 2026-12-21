package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    private final CategoryDomainFacade categories;

    public CategoryQueryFacadeImpl(CategoryDomainFacade categories) {
        this.categories = categories;
    }

    @Override
    public List<CategoryResponse> categoryTree() {
        // 一次查出全部节点，按仓储返回的 sort、id 顺序组装。子节点可能比父节点先出现。
        Map<Long, CategoryResponse> nodes = new LinkedHashMap<>();
        for (Category category : categories.findAll()) {
            nodes.put(category.getId(), CategoryConverter.INSTANCE.toResponse(category));
        }
        List<CategoryResponse> roots = new ArrayList<>();
        for (CategoryResponse node : nodes.values()) {
            if (node.getParentId() == null || node.getParentId() == 0L) {
                roots.add(node);
            } else {
                CategoryResponse parent = nodes.get(node.getParentId());
                if (parent != null) {
                    parent.getChildren().add(node);
                }
            }
        }
        return roots;
    }
}
