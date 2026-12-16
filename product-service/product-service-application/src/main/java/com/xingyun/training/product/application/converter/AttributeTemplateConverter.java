package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;

/**
 * <p> @description 属性模板 Domain -> Response 转换器（静态 INSTANCE）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplateConverter {

    /** 静态转换器实例。 */
    public static final AttributeTemplateConverter INSTANCE = new AttributeTemplateConverter();

    private AttributeTemplateConverter() {
    }

    /** 将属性模板聚合转换为响应对象。 */
    public AttributeTemplateResponse toResponse(AttributeTemplate template) {
        if (template == null) {
            return null;
        }
        AttributeTemplateResponse response = new AttributeTemplateResponse();
        response.setId(template.getId());
        response.setCategoryId(template.getCategoryId());
        response.setName(template.getName());
        response.setOptions(template.getOptions());
        response.setSkuDimension(template.getSkuDimension());
        response.setRequired(template.getRequired());
        return response;
    }
}