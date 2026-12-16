package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;

/**
 * <p> @description 属性模板写操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface AttributeTemplateCmdFacade {

    /** 新增属性模板。 */
    AttributeTemplateResponse createAttributeTemplate(AttributeTemplateCreateRequest request);
}
