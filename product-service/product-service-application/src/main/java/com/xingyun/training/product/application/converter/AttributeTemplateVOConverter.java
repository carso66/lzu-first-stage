package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 属性模板 client Response -> HTTP ResponseVO 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateVOConverter {

    AttributeTemplateVOConverter INSTANCE = Mappers.getMapper(AttributeTemplateVOConverter.class);

    AttributeTemplateVO toVO(AttributeTemplateResponse response);

    List<AttributeTemplateVO> toVOList(List<AttributeTemplateResponse> responses);
}
