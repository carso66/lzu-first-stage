package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/** 模板 HTTP VO 转客户端 Request，只复制输入，规范化与默认值留给既有用例。 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AttributeTemplateRequestConverter {
    /** 静态转换器实例，编译生成实现，不使用 Spring 注入。 */
    AttributeTemplateRequestConverter INSTANCE = Mappers.getMapper(AttributeTemplateRequestConverter.class);

    /** 保留 null 和原始名称，并复制可选值列表，避免跨层共享可变集合。 */
    AttributeTemplateCreateRequest toRequest(AttributeTemplateCreateRequestVO vo);
}
