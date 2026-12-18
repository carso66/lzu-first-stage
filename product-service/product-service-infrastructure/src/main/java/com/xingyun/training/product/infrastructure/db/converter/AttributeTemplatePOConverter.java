package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 属性模板 Domain 与 PO 转换器（MapStruct 静态实例）。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplatePOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    /** 领域对象转换为持久化对象。 */
    @Mapping(target = "requiredFlag", source = "required")
    AttributeTemplatePO toPO(AttributeTemplate template);

    /** 持久化对象转换为领域对象。 */
    @Mapping(target = "required", source = "requiredFlag")
    AttributeTemplate toDomain(AttributeTemplatePO po);

    /** 将可选值列表转换为 JSON 字符串。 */
    default String fromOptions(List<String> options) {
        return PoJsonConverter.toJson(options);
    }

    /** 将 JSON 字符串转换为可选值列表。 */
    default List<String> toOptions(String optionsJson) {
        return PoJsonConverter.toStringList(optionsJson);
    }

    /** 将布尔标记转换为数据库整型（1 是、0 否）。 */
    default Integer fromBoolean(Boolean flag) {
        if (flag == null) {
            return null;
        }
        return Boolean.TRUE.equals(flag) ? 1 : 0;
    }

    /** 将数据库整型标记转换为布尔值。 */
    default Boolean toBoolean(Integer flag) {
        if (flag == null) {
            return null;
        }
        return flag != 0;
    }
}
