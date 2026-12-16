package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板读操作门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public AttributeTemplateQueryFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    /** 属性模板列表。 */
    @Override
    public List<AttributeTemplateResponse> list(Long categoryId) {
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.list(categoryId);
        return templates.stream().map(AttributeTemplateConverter.INSTANCE::toResponse).toList();
    }
}
