package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductResponseConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** 一次读取类目列表，再在内存中按父类目挂接。 */
@Service
@RequiredArgsConstructor
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {
    private final CategoryDomainFacade categories;

    @Override
    public List<CategoryResponse> tree() {
        var sorted = categories.findAll();
        var nodes = new HashMap<Long, CategoryResponse>();
        for (var category : sorted) {
            nodes.put(category.getId(), ProductResponseConverter.INSTANCE.toResponse(category));
        }
        var roots = new ArrayList<CategoryResponse>();
        for (var category : sorted) {
            CategoryResponse node = nodes.get(category.getId());
            CategoryResponse parent = nodes.get(category.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }
}
