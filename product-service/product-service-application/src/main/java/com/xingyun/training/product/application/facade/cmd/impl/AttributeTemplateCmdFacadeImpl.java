package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.converter.AttributeTemplateRequestConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 属性池写操作门面：名称唯一（4005）与默认值由领域层保证。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public AttributeTemplateCmdFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    /**
     * 新增属性：属性池内名称唯一。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttributeTemplateResponse create(AttributeTemplateCreateRequest request) {
        AttributeTemplate saved = attributeTemplateDomainFacade.create(
                AttributeTemplateRequestConverter.INSTANCE.toDomain(request));
        return AttributeTemplateConverter.INSTANCE.toResponse(saved);
    }
}
