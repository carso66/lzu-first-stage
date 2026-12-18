package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性模板领域对象与契约响应转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateConverter {

    /** 静态转换器实例。 */
    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    /** 将属性模板聚合转换为响应对象。 */
    AttributeTemplateResponse toResponse(AttributeTemplate template);
}
