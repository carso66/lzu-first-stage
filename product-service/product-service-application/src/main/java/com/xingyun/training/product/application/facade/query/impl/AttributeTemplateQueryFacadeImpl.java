package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {

    private final AttributeTemplateDomainFacade templates;

    public AttributeTemplateQueryFacadeImpl(AttributeTemplateDomainFacade templates) {
        this.templates = templates;
    }

    @Override
    public List<AttributeTemplateResponse> listAttributeTemplates(Long categoryId) {
        return templates.listByCategoryId(categoryId).stream()
                .map(AttributeTemplateConverter.INSTANCE::toResponse)
                .toList();
    }
}
