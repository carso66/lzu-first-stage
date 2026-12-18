package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

/**
 * <p> @description 属性模板写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateCmdFacade {

    /** 新增属性模板（同类目属性名不重）。 */
    AttributeTemplateResponse create(AttributeTemplateCreateRequest request);
}
