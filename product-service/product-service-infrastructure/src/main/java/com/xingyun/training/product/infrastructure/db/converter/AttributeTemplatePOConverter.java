package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.util.JsonUtils;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 属性模板 Domain <-> PO 转换器（MapStruct 静态 INSTANCE，含 options JSON 与布尔位互转）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplatePOConverter {

    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    @Mapping(target = "requiredFlag", source = "required")
    AttributeTemplatePO toPO(AttributeTemplate template);

    @Mapping(target = "required", source = "requiredFlag")
    AttributeTemplate toDomain(AttributeTemplatePO po);

    default String optionsToJson(List<String> options) {
        return JsonUtils.toJson(options);
    }

    default List<String> jsonToOptions(String json) {
        return JsonUtils.toList(json);
    }

    default Integer booleanToFlag(Boolean value) {
        return value == null ? 0 : (value ? 1 : 0);
    }

    default Boolean flagToBoolean(Integer value) {
        return value != null && value == 1;
    }
}
