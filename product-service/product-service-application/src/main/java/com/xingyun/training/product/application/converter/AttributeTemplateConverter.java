package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性池出参转换器：Domain -> Response。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateConverter {

    /** 静态转换器实例。 */
    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    /**
     * 属性聚合转响应对象。
     */
    AttributeTemplateResponse toResponse(AttributeTemplate template);
}
