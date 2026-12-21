package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

/** 属性模板写用例入口，后续由对外门面转发，不由 Controller 直接调用。 */
public interface AttributeTemplateCmdFacade {
    /** 仅 SELLER 可创建模板，在同一本地事务中校验、查重并保存。 */
    AttributeTemplateResponse create(AttributeTemplateCreateRequest request);
}
