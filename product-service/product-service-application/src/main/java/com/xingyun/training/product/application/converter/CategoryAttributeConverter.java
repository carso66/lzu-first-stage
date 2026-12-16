package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p> @description 类目属性出参转换器：关系实体 + 属性定义两个来源合成一个响应（跨聚合 enrich）；
 * <p> 属性定义缺失时允许为空，避免脏关系把整个列表查询打断。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryAttributeConverter {

    /** 静态转换器实例。 */
    CategoryAttributeConverter INSTANCE = Mappers.getMapper(CategoryAttributeConverter.class);

    /**
     * 关系实体 + 属性定义转响应：关系字段取 required/sort，定义字段取 name/options/skuDimension。
     */
    @Mapping(target = "attributeId", source = "relation.attributeId")
    @Mapping(target = "required", source = "relation.required")
    @Mapping(target = "sort", source = "relation.sort")
    @Mapping(target = "attributeName", source = "template.name")
    @Mapping(target = "options", source = "template.options")
    @Mapping(target = "skuDimension", source = "template.skuDimension")
    CategoryAttributeResponse toResponse(CategoryAttribute relation, AttributeTemplate template);

    /**
     * 批量装配：先按 attributeId 建一次 Map，再逐个合成，避免 N+1。
     */
    default List<CategoryAttributeResponse> toResponseList(List<CategoryAttribute> relations,
                                                           List<AttributeTemplate> templates) {
        if (relations == null || relations.isEmpty()) {
            return List.of();
        }
        Map<Long, AttributeTemplate> templateMap = templates == null ? Map.of() : templates.stream()
                .filter(template -> template != null && template.getId() != null)
                .collect(Collectors.toMap(AttributeTemplate::getId, template -> template, (left, right) -> left));
        return relations.stream()
                .map(relation -> toResponse(relation, templateMap.get(relation.getAttributeId())))
                .toList();
    }
}
