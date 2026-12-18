package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductResponseConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 先确认类目存在，然后保存该类目的新属性规则。 */
@Service
@RequiredArgsConstructor
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {
    private final CategoryDomainFacade categories;
    private final AttributeTemplateDomainFacade templates;

    @Override
    @Transactional
    public AttributeTemplateResponse create(AttributeTemplateCreateRequest request) {
        categories.getById(request.getCategoryId());
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(request.getCategoryId());
        template.setName(request.getName().strip());
        template.setOptions(request.getOptions());
        template.setSkuDimension(Boolean.TRUE.equals(request.getSkuDimension()));
        template.setRequired(Boolean.TRUE.equals(request.getRequired()));
        return ProductResponseConverter.INSTANCE.toResponse(templates.save(template));
    }
}
