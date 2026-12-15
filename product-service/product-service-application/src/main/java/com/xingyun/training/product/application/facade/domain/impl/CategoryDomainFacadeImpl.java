package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * <p> @description 类目领域门面：单聚合原子能力组合，规则委托 {@link CategoryDomainService}；
 * <p> 判空统一抛 BizException，禁止把 null 继续向下传（§四.1）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    /** 顶级类目的父 id */
    private static final long ROOT_PARENT_ID = 0L;
    /** 默认排序值 */
    private static final int DEFAULT_SORT = 0;

    private final CategoryRepository categoryRepository;

    public CategoryDomainFacadeImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /**
     * 创建类目：校验同级重名与父类目，补齐 level / sort / status 后落库。
     */
    @Override
    public Category create(Category category) {
        if (category == null || isBlank(category.getName())) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Long parentId = normalizeParentId(category.getParentId());
        Category parent = loadParent(parentId);
        if (!isRoot(parentId)) {
            CategoryDomainService.checkParent(parent);
        }
        CategoryDomainService.checkSiblingName(categoryRepository.existsSiblingName(parentId, category.getName(), null));
        category.setParentId(parentId);
        category.setLevel(CategoryDomainService.calculateLevel(parent));
        if (category.getSort() == null) {
            category.setSort(DEFAULT_SORT);
        }
        if (category.getStatus() == null) {
            category.setStatus(CommonStatusEnum.ENABLED.getCode());
        } else {
            CommonStatusEnum.from(category.getStatus());
        }
        return categoryRepository.save(category);
    }

    /**
     * 更新类目：null 字段表示不修改；改父级时先防成环再重算 level，最后由仓储做差异局部更新。
     */
    @Override
    public Category update(Category category) {
        if (category == null || category.getId() == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Long id = category.getId();
        Category existing = categoryRepository.findById(id, false)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
        Long targetParentId = normalizeParentId(
                category.getParentId() == null ? existing.getParentId() : category.getParentId());
        String targetName = category.getName() == null ? existing.getName() : category.getName();
        if (isBlank(targetName)) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Integer targetStatus = category.getStatus() == null ? existing.getStatus() : category.getStatus();
        CommonStatusEnum.from(targetStatus);
        Integer targetSort = category.getSort() == null ? existing.getSort() : category.getSort();

        Category parent = loadParent(targetParentId);
        if (!isRoot(targetParentId)) {
            CategoryDomainService.checkParent(parent);
        }
        if (!Objects.equals(targetParentId, existing.getParentId())) {
            CategoryDomainService.checkNoCycle(id, targetParentId,
                    parentIdToLoad -> categoryRepository.findById(parentIdToLoad, false).orElse(null));
        }
        CategoryDomainService.checkSiblingName(
                categoryRepository.existsSiblingName(targetParentId, targetName, id));
        Integer targetLevel = CategoryDomainService.calculateLevel(parent);

        categoryRepository.update(id, target -> {
            target.setParentId(targetParentId);
            target.setName(targetName);
            target.setLevel(targetLevel);
            target.setSort(targetSort);
            target.setStatus(targetStatus);
        });
        return categoryRepository.findById(id, false)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
    }

    /**
     * 按 id 查询类目；withAttributes 决定是否一并加载属性关系。
     */
    @Override
    public Category getById(Long id, boolean withAttributes) {
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return categoryRepository.findById(id, withAttributes)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
    }

    /**
     * 查询全部有效类目（树组装用，不加载属性关系）。
     */
    @Override
    public List<Category> listAll() {
        return categoryRepository.findAll(false);
    }

    /**
     * 覆盖保存属性关系：请求集合即最终集合，差集为解绑；重复 attributeId 属于非法请求。
     */
    @Override
    public void overwriteAttributes(Long categoryId, List<CategoryAttribute> attributes) {
        if (categoryId == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Category category = categoryRepository.findById(categoryId, true)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));

        List<CategoryAttribute> targets = new ArrayList<>();
        Set<Long> targetIds = new LinkedHashSet<>();
        if (attributes != null) {
            for (CategoryAttribute attribute : attributes) {
                if (attribute == null || attribute.getAttributeId() == null
                        || !targetIds.add(attribute.getAttributeId())) {
                    throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
                }
                attribute.setCategoryId(categoryId);
                if (attribute.getRequired() == null) {
                    attribute.setRequired(Boolean.FALSE);
                }
                if (attribute.getSort() == null) {
                    attribute.setSort(targets.size());
                }
                targets.add(attribute);
            }
        }
        if (!targets.isEmpty()) {
            categoryRepository.saveAttributes(targets);
        }

        List<Long> existingIds = category.getAttributes() == null ? List.of() : category.getAttributes().stream()
                .map(CategoryAttribute::getAttributeId)
                .filter(Objects::nonNull)
                .toList();
        List<Long> removedIds = existingIds.stream()
                .filter(attributeId -> !targetIds.contains(attributeId))
                .toList();
        if (!removedIds.isEmpty()) {
            categoryRepository.removeAttributes(categoryId, removedIds);
        }
    }

    /**
     * 父 id 归一：null 视作顶级。
     */
    private Long normalizeParentId(Long parentId) {
        return parentId == null ? ROOT_PARENT_ID : parentId;
    }

    /**
     * 是否顶级类目。
     */
    private boolean isRoot(Long parentId) {
        return parentId == null || parentId == ROOT_PARENT_ID;
    }

    /**
     * 取父类目，顶级返回 null（不产生多余查询）。
     */
    private Category loadParent(Long parentId) {
        if (isRoot(parentId)) {
            return null;
        }
        return categoryRepository.findById(parentId, false).orElse(null);
    }

    /**
     * 空串判定。
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
