package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

/**
 * <p> @description 属性池写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateCmdFacade {

    /**
     * 新增属性：属性池内名称唯一（4005）。
     */
    AttributeTemplateResponse create(AttributeTemplateCreateRequest request);
}
