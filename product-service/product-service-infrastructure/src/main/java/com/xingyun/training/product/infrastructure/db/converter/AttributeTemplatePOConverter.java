package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface AttributeTemplatePOConverter {
    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    @Mapping(target = "options", source = "options", qualifiedByName = "writeOptions")
    @Mapping(target = "skuDimension", source = "skuDimension", qualifiedByName = "toFlag")
    @Mapping(target = "requiredFlag", source = "required", qualifiedByName = "toFlag")
    AttributeTemplatePO toPO(AttributeTemplate source);

    @Mapping(target = "options", source = "options", qualifiedByName = "readOptions")
    @Mapping(target = "skuDimension", source = "skuDimension", qualifiedByName = "fromFlag")
    @Mapping(target = "required", source = "requiredFlag", qualifiedByName = "fromFlag")
    AttributeTemplate toDomain(AttributeTemplatePO source);

    @Named("writeOptions")
    default String writeOptions(List<String> value) {
        return value == null ? null : JsonCodec.write(value);
    }

    @Named("readOptions")
    default List<String> readOptions(String value) {
        return value == null ? List.of() : JsonCodec.read(value, new TypeReference<>() {});
    }

    @Named("toFlag")
    default Integer toFlag(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }

    @Named("fromFlag")
    default Boolean fromFlag(Integer value) {
        return value != null && value == 1;
    }
}
