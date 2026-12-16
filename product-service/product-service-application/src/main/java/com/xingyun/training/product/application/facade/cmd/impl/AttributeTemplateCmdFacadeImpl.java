package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import org.springframework.stereotype.Service;

/**
 * <p> @description 属性模板写操作门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    private final CategoryDomainFacade categoryDomainFacade;

    public AttributeTemplateCmdFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                          CategoryDomainFacade categoryDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.categoryDomainFacade = categoryDomainFacade;
    }

    /** 新增属性模板：先校验类目存在，再校验同类目属性名唯一。 */
    @Override
    public AttributeTemplateResponse create(AttributeTemplateCreateRequest request) {
        // 类目不存在将抛出 4001
        categoryDomainFacade.getById(request.getCategoryId());
        AttributeTemplate template = attributeTemplateDomainFacade.create(request.getCategoryId(),
                request.getName(), request.getOptions(), request.getSkuDimension(), request.getRequired());
        return AttributeTemplateConverter.INSTANCE.toResponse(template);
    }
}
