package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/** 模板客户端响应转 HTTP 响应，不将内部 Response 直接作为 Controller 返回类型。 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AttributeTemplateVOConverter {
    /** 与其他转换器一致，使用静态 MapStruct 实例。 */
    AttributeTemplateVOConverter INSTANCE = Mappers.getMapper(AttributeTemplateVOConverter.class);

    /** 映射完整六个字段，复制可选值列表。 */
    AttributeTemplateResponseVO toVO(AttributeTemplateResponse response);

    /** 列表保持既有顺序，无匹配时将空列表转换为空列表。 */
    List<AttributeTemplateResponseVO> toVOList(List<AttributeTemplateResponse> responses);
}
