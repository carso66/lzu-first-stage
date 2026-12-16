package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryAttributeConverter;
import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description 类目写操作门面：只做「转换 + 编排 + 事务」，规则全部下沉到 DomainFacade/DomainService；
 * <p> @Transactional 只加在写方法上，禁止 public 方法之间 this 自调用（事务代理会失效）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public CategoryCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                 AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    /**
     * 新增类目：Request -> Domain 后交给领域门面（重名 4002 / 父级 4001 / 层级计算都在下层）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryResponse create(CategoryCreateRequest request) {
        Category saved = categoryDomainFacade.create(CategoryRequestConverter.INSTANCE.toDomain(request));
        return CategoryConverter.INSTANCE.toResponse(saved);
    }

    /**
     * 修改类目：null 字段表示不修改，改父级由领域门面做防成环与 level 重算。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryResponse update(CategoryUpdateRequest request) {
        Category updated = categoryDomainFacade.update(CategoryRequestConverter.INSTANCE.toDomain(request));
        return CategoryConverter.INSTANCE.toResponse(updated);
    }

    /**
     * 覆盖保存类目属性：先判类目存在（4001），再批量校验属性存在（404），最后全量覆盖 + 差集解绑。
     * <p> 返回值直接由本次提交的绑定项 + 属性池定义合成，不再回查一次（写入后对象已被领域门面回填）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CategoryAttributeResponse> saveAttributes(CategoryAttributesSaveRequest request) {
        categoryDomainFacade.getById(request.getCategoryId(), false);
        List<CategoryAttribute> attributes = request.getAttributes() == null
                ? List.of()
                : CategoryRequestConverter.INSTANCE.toAttributeList(request.getAttributes());
        List<Long> attributeIds = attributes.stream()
                .map(CategoryAttribute::getAttributeId)
                .filter(Objects::nonNull)
                .toList();
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.findByIds(attributeIds);
        if (templates.size() < attributeIds.stream().distinct().count()) {
            throw new BizException(ProductServiceErrorCode.NOT_FOUND);
        }
        categoryDomainFacade.overwriteAttributes(request.getCategoryId(), attributes);
        return CategoryAttributeConverter.INSTANCE.toResponseList(attributes, templates);
    }
}
