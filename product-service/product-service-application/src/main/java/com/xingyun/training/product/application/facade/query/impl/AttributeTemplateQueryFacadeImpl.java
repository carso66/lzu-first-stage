package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.ProductResponseConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 查询所有属性模板，或仅查询指定类目下的模板。 */
@Service
@RequiredArgsConstructor
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {
    private final AttributeTemplateDomainFacade templates;

    @Override
    public List<AttributeTemplateResponse> list(Long categoryId) {
        return templates.list(categoryId).stream().map(ProductResponseConverter.INSTANCE::toResponse).toList();
    }
}
