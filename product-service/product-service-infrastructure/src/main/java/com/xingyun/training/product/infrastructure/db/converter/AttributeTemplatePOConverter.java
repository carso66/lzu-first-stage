package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 属性模板 Domain <-> PO 转换器（MapStruct）。
 * <p> options 列表与 JSON 字符串、Boolean 与 0/1 通过 default 方法转换。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplatePOConverter {

    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mapping(target = "requiredFlag", source = "required")
    AttributeTemplatePO toPO(AttributeTemplate template);

    @Mapping(target = "required", source = "requiredFlag")
    AttributeTemplate toDomain(AttributeTemplatePO po);

    default Integer toInteger(Boolean value) {
        return value == null ? null : (value ? 1 : 0);
    }

    default Boolean toBoolean(Integer value) {
        return value == null ? null : (value == 1);
    }

    default String toOptionsJson(List<String> options) {
        if (options == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    default List<String> toOptionsList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
