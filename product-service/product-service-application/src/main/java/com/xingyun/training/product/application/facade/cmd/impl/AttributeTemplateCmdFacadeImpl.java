package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    private final CategoryDomainFacade categories;
    private final AttributeTemplateDomainFacade templates;
    private final UserAbilityProvider users;

    public AttributeTemplateCmdFacadeImpl(CategoryDomainFacade categories, AttributeTemplateDomainFacade templates,
                                          UserAbilityProvider users) {
        this.categories = categories;
        this.templates = templates;
        this.users = users;
    }

    @Override
    @Transactional
    public AttributeTemplateResponse createAttributeTemplate(AttributeTemplateCreateRequest request) {
        users.requireEnabledSeller();
        Long categoryId = request.getCategoryId();
        categories.getById(categoryId);
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "属性名不能为空");
        }
        String name = request.getName().strip();
        AttributeTemplateDomainService.assertNameUnique(templates.existsByCategoryIdAndName(categoryId, name));
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setOptions(request.getOptions());
        template.setRequired(Boolean.TRUE.equals(request.getRequired()));
        template.setSkuDimension(Boolean.TRUE.equals(request.getSkuDimension()));
        return AttributeTemplateConverter.INSTANCE.toResponse(templates.create(template));
    }
}
