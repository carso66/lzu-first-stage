package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 类目读操作门面实现：两遍扫描组装多级类目树。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    private static final long ROOT_PARENT_ID = 0L;

    private final CategoryDomainFacade categoryDomainFacade;

    /** 查询完整类目树，无数据时返回空列表。 */
    @Override
    public List<CategoryResponse> categoryTree() {
        List<Category> categories = categoryDomainFacade.findAll();
        if (categories == null || categories.isEmpty()) {
            return List.of();
        }
        Map<Long, CategoryResponse> nodeMap = new LinkedHashMap<>(categories.size());
        for (Category category : categories) {
            if (category == null || category.getId() == null) {
                continue;
            }
            CategoryResponse response = CategoryConverter.INSTANCE.toResponse(category);
            if (response.getChildren() == null) {
                response.setChildren(new ArrayList<>());
            }
            nodeMap.put(category.getId(), response);
        }

        List<CategoryResponse> roots = new ArrayList<>();
        for (Category category : categories) {
            if (category == null || category.getId() == null) {
                continue;
            }
            CategoryResponse node = nodeMap.get(category.getId());
            Long parentId = category.getParentId();
            if (parentId == null || parentId == ROOT_PARENT_ID) {
                roots.add(node);
            } else {
                CategoryResponse parent = nodeMap.get(parentId);
                if (parent != null) {
                    parent.getChildren().add(node);
                }
            }
        }
        return roots;
    }
}
