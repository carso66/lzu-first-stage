package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性池 HTTP 出参转换器：Response -> ResponseVO。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateVOConverter {

    /** 静态转换器实例。 */
    AttributeTemplateVOConverter INSTANCE = Mappers.getMapper(AttributeTemplateVOConverter.class);

    /**
     * 属性响应转 VO。
     */
    AttributeTemplateResponseVO toVO(AttributeTemplateResponse response);
}
