package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.CategoryAttributeConverter;
import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p> @description 类目读操作门面：树用「1 次查询 + O(N) 内存组装」，属性列表用「1 次 IN 批量 enrich」，
 * <p> 禁止在循环里查库（N+1）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public CategoryQueryFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                   AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    /**
     * 类目树：先一次性转成节点 Map，再遍历一遍挂 children；parentId=0 或父节点不在结果里的都当根。
     */
    @Override
    public List<CategoryResponse> tree() {
        List<Category> categories = categoryDomainFacade.listAll();
        if (categories == null || categories.isEmpty()) {
            return List.of();
        }
        Map<Long, CategoryResponse> nodes = new LinkedHashMap<>(categories.size());
        for (Category category : categories) {
            nodes.put(category.getId(), CategoryConverter.INSTANCE.toResponse(category));
        }
        List<CategoryResponse> roots = new ArrayList<>();
        for (Category category : categories) {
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

    /**
     * 查询类目已挂载属性：关系来自 Category 聚合，属性定义用 1 次 IN 查询回填。
     */
    @Override
    public List<CategoryAttributeResponse> listAttributes(CategoryAttributesListRequest request) {
        Category category = categoryDomainFacade.getById(request.getCategoryId(), true);
        List<Long> attributeIds = attributeIds(category);
        return CategoryAttributeConverter.INSTANCE.toResponseList(
                category.getAttributes(), attributeTemplateDomainFacade.findByIds(attributeIds));
    }

    /**
     * 关系里的属性 id 列表（空集合安全）。
     */
    private List<Long> attributeIds(Category category) {
        if (category == null || category.getAttributes() == null || category.getAttributes().isEmpty()) {
            return List.of();
        }
        return category.getAttributes().stream()
                .map(CategoryAttribute::getAttributeId)
                .filter(Objects::nonNull)
                .toList();
    }
}
