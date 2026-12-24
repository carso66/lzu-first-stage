package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.security.SellerRoleGuard;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.springframework.stereotype.Service;

/**
 * 属性模板写门面实现。
 */
@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public AttributeTemplateCmdFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    @Override
    public AttributeTemplateResponse create(AttributeTemplateCreateRequest request) {
        SellerRoleGuard.assertSeller();
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(request.getCategoryId());
        template.setName(request.getName() == null ? null : request.getName().trim());
        template.setOptions(request.getOptions());
        template.setSkuDimension(request.getSkuDimension());
        template.setRequired(request.getRequired());
        return AttributeTemplateConverter.INSTANCE.toResponse(attributeTemplateDomainFacade.create(template));
    }
}
