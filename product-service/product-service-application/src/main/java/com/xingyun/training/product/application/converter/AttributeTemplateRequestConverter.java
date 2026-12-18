package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性模板请求转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateRequestConverter {

    /** 静态转换器实例。 */
    AttributeTemplateRequestConverter INSTANCE = Mappers.getMapper(AttributeTemplateRequestConverter.class);

    /** 新增属性模板。 */
    AttributeTemplateCreateRequest toRequest(AttributeTemplateCreateRequestVO vo);
}
