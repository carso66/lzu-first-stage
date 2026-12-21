package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 属性模板查询门面实现。
 */
@Service
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public AttributeTemplateQueryFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    @Override
    public List<AttributeTemplateResponse> list(Long categoryId) {
        return attributeTemplateDomainFacade.listByCategoryId(categoryId).stream()
                .map(AttributeTemplateConverter.INSTANCE::toResponse)
                .toList();
    }
}
