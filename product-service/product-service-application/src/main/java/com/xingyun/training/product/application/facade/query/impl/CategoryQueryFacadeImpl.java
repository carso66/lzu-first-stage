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

/**
 * <p> @description 类目读操作门面实现：一次查询 + O(N) 内存建树，杜绝递归查库。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    private final CategoryDomainFacade categoryDomainFacade;

    public CategoryQueryFacadeImpl(CategoryDomainFacade categoryDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
    }

    /** 组装类目树。 */
    @Override
    public List<CategoryResponse> tree() {
        List<Category> all = categoryDomainFacade.findAll();
        Map<Long, CategoryResponse> nodeMap = new LinkedHashMap<>();
        for (Category category : all) {
            nodeMap.put(category.getId(), CategoryConverter.INSTANCE.toResponse(category));
        }

        List<CategoryResponse> roots = new ArrayList<>();
        for (Category category : all) {
            CategoryResponse node = nodeMap.get(category.getId());
            Long parentId = category.getParentId();
            if (parentId == null || parentId == 0L) {
                roots.add(node);
                continue;
            }
            CategoryResponse parent = nodeMap.get(parentId);
            if (parent != null) {
                parent.getChildren().add(node);
            } else {
                roots.add(node);
            }
        }
        return roots;
    }
}
