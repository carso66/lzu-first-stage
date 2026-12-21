package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;

import java.util.List;

/**
 * <p> @description 属性模板读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateQueryFacade {

    /** 属性模板列表（可选 categoryId）。 */
    List<AttributeTemplateResponse> list(Long categoryId);
}
