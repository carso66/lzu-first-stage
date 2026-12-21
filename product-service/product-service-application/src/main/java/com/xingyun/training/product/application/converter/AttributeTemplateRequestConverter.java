package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 属性模板 HTTP RequestVO -> client Request 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateRequestConverter {

    AttributeTemplateRequestConverter INSTANCE = Mappers.getMapper(AttributeTemplateRequestConverter.class);

    AttributeTemplateCreateRequest toRequest(AttributeTemplateCreateRequestVO vo);
}
