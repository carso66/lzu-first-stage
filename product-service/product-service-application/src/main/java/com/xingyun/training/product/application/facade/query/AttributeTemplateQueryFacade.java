package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import java.util.List;

/** 属性模板查询用例。 */
public interface AttributeTemplateQueryFacade {
    List<AttributeTemplateResponse> list(Long categoryId);
}
