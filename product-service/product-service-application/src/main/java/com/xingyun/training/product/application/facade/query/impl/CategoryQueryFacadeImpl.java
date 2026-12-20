package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.CategoryDomainFacadeImpl;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 类目树查询实现：一次读取数据，在内存中组装父子关系
 *
 * @author 令小刚
 */
@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    /** 类目数据读取入口 */
    private final CategoryDomainFacade categoryDomainFacade;

    /** 通过构造方法注入领域门面 */
    public CategoryQueryFacadeImpl(CategoryDomainFacade categoryDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
    }

    /**
     * 查询全部结点，排序后挂接父子关系
     *
     * @return 已组装的顶级结点列表
     */
    @Override
    public List<CategoryResponse> tree() {

        // 全程只调用一次全部查询，循环中不再访问数据库。
        List<Category> categories = categoryDomainFacade.findAll();

        // 准备两个容器（nodes 用于遍历与排序   nodeMap 用于通过编号快速找到父节点）
        List<CategoryResponse> nodes = new ArrayList<>();
        Map<Long, CategoryResponse> nodeMap = new HashMap<>();

        // 第一遍：转换所有结点，确保挂接前父节点已经在索引中
        for (Category category : categories) {
            CategoryResponse node =
                    CategoryConverter.INSTANCE.toResponse(category);
            nodes.add(node);
            nodeMap.put(node.getId(), node);
        }

        // 按照 sort 升序，空排序值放到最后，同值时按照编号保证结果稳定
        nodes.sort(Comparator
                .comparing(  // 主排序（按照 sort 升序，非空值按自然升序）
                        CategoryResponse::getSort,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
                .thenComparing(CategoryResponse::getId)); // 次排序：按 id 升序

        // 最终只返回顶级列表，下级结点通过 children 访问
        List<CategoryResponse> roots = new ArrayList<>();

        // 第二遍，顶级加入 roots，其他结点加入父节点的 children
        for (CategoryResponse node : nodes) {
            if (Objects.equals(
                  node.getParentId(), CategoryConstants.ROOT_PARENT_ID)) {
                roots.add(node);
            } else {
                CategoryResponse parent = nodeMap.get(node.getParentId());

                // 不把缺少父节点的异常记录偷偷提升为顶级类目
                if (parent == null) {
                    throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
                }

                parent.getChildren().add(node);
            }
        }

        return roots;
    }
}