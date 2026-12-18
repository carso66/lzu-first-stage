package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 属性模板写操作门面实现。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    /** 新增属性模板，先校验所属类目存在再查重落库。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttributeTemplateResponse createAttributeTemplate(AttributeTemplateCreateRequest request) {
        if (request == null || request.getCategoryId() == null
                || request.getName() == null || request.getName().isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        categoryDomainFacade.getById(request.getCategoryId());

        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(request.getCategoryId());
        template.setName(request.getName().trim());
        template.setOptions(request.getOptions());
        template.setSkuDimension(Boolean.TRUE.equals(request.getSkuDimension()));
        template.setRequired(Boolean.TRUE.equals(request.getRequired()));

        AttributeTemplate saved = attributeTemplateDomainFacade.create(template);
        return AttributeTemplateConverter.INSTANCE.toResponse(saved);
    }
}
