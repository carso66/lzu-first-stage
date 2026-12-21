package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 属性模板聚合根 → 属性模板响应 DTO 转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateConverter {

    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    /**
     * AttributeTemplate → AttributeTemplateResponse（字段同名同型，全自动映射）。
     */
    AttributeTemplateResponse toResponse(AttributeTemplate template);
}
