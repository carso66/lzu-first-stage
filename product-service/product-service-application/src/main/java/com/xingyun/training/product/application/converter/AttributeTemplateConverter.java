package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 属性模板 Domain -> Response 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateConverter {

    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    AttributeTemplateResponse toResponse(AttributeTemplate template);
}
