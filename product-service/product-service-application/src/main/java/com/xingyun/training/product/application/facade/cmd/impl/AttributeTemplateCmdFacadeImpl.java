package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 属性模板写操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {

    /** 新增属性模板。 */
    @Override
    public AttributeTemplateResponse createAttributeTemplate(AttributeTemplateCreateRequest request) {
        throw new UnsupportedOperationException("待 S2 评审后实现新增属性模板");
    }
}
