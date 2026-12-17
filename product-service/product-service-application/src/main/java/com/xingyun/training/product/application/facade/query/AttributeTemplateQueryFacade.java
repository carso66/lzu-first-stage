package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;

import java.util.List;

/**
 * 属性模板查询门面。
 */
public interface AttributeTemplateQueryFacade {

    /** 查询全部或指定类目的属性模板 */
    List<AttributeTemplateResponse> listAttributeTemplates(
            Long categoryId);
}