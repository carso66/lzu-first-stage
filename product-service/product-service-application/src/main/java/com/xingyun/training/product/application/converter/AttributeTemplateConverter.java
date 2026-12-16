package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性池对象转换器：Request -> Domain、Domain -> Response。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateConverter {

    /** 静态转换器实例。 */
    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    /**
     * 新增属性请求转领域对象：skuDimension 缺省值由领域服务补齐。
     */
    AttributeTemplate toDomain(AttributeTemplateCreateRequest request);

    /**
     * 属性聚合转响应对象。
     */
    AttributeTemplateResponse toResponse(AttributeTemplate template);
}
