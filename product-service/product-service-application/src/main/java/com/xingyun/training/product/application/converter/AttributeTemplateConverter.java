package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/** 属性模板领域对象转客户端响应，不向外暴露聚合或数据库 JSON 文本。 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AttributeTemplateConverter {
    /** 沿用静态 MapStruct 实例，不使用 Spring 注入。 */
    AttributeTemplateConverter INSTANCE = Mappers.getMapper(AttributeTemplateConverter.class);

    /** 转换单个模板；仓储元数据只输出客户端契约已有的 id，不扩充响应字段。 */
    AttributeTemplateResponse toResponse(AttributeTemplate template);

    /** 保持输入列表顺序，不在转换时额外排序、过滤或拼装 SKU。 */
    List<AttributeTemplateResponse> toResponses(List<AttributeTemplate> templates);
}
