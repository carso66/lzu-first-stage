package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

/**
 * 属性模板写操作门面。
 */
public interface AttributeTemplateCmdFacade {

    /** 新增属性模板 */
    AttributeTemplateResponse createAttributeTemplate(
            AttributeTemplateCreateRequest request);
}