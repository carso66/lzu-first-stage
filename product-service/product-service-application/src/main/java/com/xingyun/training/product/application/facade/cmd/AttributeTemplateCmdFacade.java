package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

/** 属性模板写入用例。 */
public interface AttributeTemplateCmdFacade {
    AttributeTemplateResponse create(AttributeTemplateCreateRequest request);
}
