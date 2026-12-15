package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;

import java.util.List;

/**
 * <p> @description 属性池读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateQueryFacade {

    /**
     * 属性池列表：keyword 为空时返回全部。
     */
    List<AttributeTemplateResponse> list(AttributeTemplateListRequest request);
}
