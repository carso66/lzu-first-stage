package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性池入参转换器：Request -> Domain。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateRequestConverter {

    /** 静态转换器实例。 */
    AttributeTemplateRequestConverter INSTANCE = Mappers.getMapper(AttributeTemplateRequestConverter.class);

    /**
     * 新增属性请求转领域对象：skuDimension 缺省值由领域服务补齐。
     */
    AttributeTemplate toDomain(AttributeTemplateCreateRequest request);
}
