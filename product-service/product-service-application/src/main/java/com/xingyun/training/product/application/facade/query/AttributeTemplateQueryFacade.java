package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;

import java.util.List;

/**
 * <p> @description 属性模板读操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface AttributeTemplateQueryFacade {

    /** 按类目查询属性模板。 */
    List<AttributeTemplateResponse> listAttributeTemplates(Long categoryId);
}
