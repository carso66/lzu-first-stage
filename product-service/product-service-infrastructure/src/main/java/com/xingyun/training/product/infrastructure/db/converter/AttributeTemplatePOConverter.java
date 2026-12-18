package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 属性模板领域对象与数据库对象转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplatePOConverter {

    AttributeTemplatePOConverter INSTANCE =
            Mappers.getMapper(AttributeTemplatePOConverter.class);

    ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    /** 领域对象转换为数据库对象 */
    @Mapping(source = "required", target = "requiredFlag")
    AttributeTemplatePO toPO(AttributeTemplate template);

    /** 数据库对象转换为领域对象 */
    @Mapping(source = "requiredFlag", target = "required")
    AttributeTemplate toDomain(AttributeTemplatePO po);

    /** Boolean转换为Integer */
    default Integer toFlag(Boolean value) {

        if (value == null) {
            return null;
        }

        return value ? 1 : 0;
    }

    /** Integer转换为Boolean */
    default Boolean fromFlag(Integer value) {

        if (value == null) {
            return null;
        }

        return switch (value) {
            case 1 -> true;
            case 0 -> false;
            default -> throw new BizException(ErrorCode.INTERNAL_ERROR);
        };
    }

    /** 属性选项集合转换为JSON字符串 */
    default String writeOptions(List<String> options) {

        if (options == null) {
            return null;
        }

        try {
            return JSON.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR);
            error.initCause(e);
            throw error;
        }
    }

    /** JSON字符串转换为属性选项集合 */
    default List<String> readOptions(String text) {

        if (text == null) {
            return null;
        }

        try {
            return JSON.readValue(
                    text,
                    new TypeReference<List<String>>() {}
            );
        } catch (JsonProcessingException e) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR);
            error.initCause(e);
            throw error;
        }
    }
}