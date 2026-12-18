package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板读操作门面实现。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    /** 按类目查询属性模板，省略类目时返回全部。 */
    @Override
    public List<AttributeTemplateResponse> listAttributeTemplates(Long categoryId) {
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.list(categoryId);
        if (templates == null || templates.isEmpty()) {
            return List.of();
        }
        return templates.stream()
                .map(AttributeTemplateConverter.INSTANCE::toResponse)
                .toList();
    }
}
