package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性池读操作门面：keyword 空白按「不过滤」处理。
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

    /**
     * 属性池列表。
     */
    @Override
    public List<AttributeTemplateResponse> list(AttributeTemplateListRequest request) {
        String keyword = request == null || request.getKeyword() == null || request.getKeyword().isBlank()
                ? null
                : request.getKeyword().trim();
        return attributeTemplateDomainFacade.list(keyword).stream()
                .map(AttributeTemplateConverter.INSTANCE::toResponse)
                .toList();
    }
}
