package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;

import java.util.List;

/** 属性模板只读用例，不要求 SELLER；HTTP 登录校验沿用统一拦截器。 */
public interface AttributeTemplateQueryFacade {
    /** null 查询全部，正整数按类目查询；无匹配返回空列表，非正数报参数错误。 */
    List<AttributeTemplateResponse> list(Long categoryId);
}
