package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/** 属性模板领域对象与 PO 的静态转换器，明确集合和布尔字段的存储边界。 */
@Mapper(builder = @Builder(disableBuilder = true),
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        uses = AttributeOptionsJsonConverter.class)
public interface AttributeTemplatePOConverter {
    /** 实现由 MapStruct 编译生成，不使用 Spring 注入。 */
    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    /** 所有同名字段自动映射，特殊类型和 required_flag 明确指定，防止漏字段。 */
    @Mapping(target = "options", source = "options", qualifiedByName = "optionsToJson")
    @Mapping(target = "skuDimension", source = "skuDimension", qualifiedByName = "flagToCode")
    @Mapping(target = "requiredFlag", source = "required", qualifiedByName = "flagToCode")
    AttributeTemplatePO toPO(AttributeTemplate template);

    /** 读取必须经过严格解析，不能使用会把未知数字当 true 的宽松布尔转换。 */
    @Mapping(target = "options", source = "options", qualifiedByName = "jsonToOptions")
    @Mapping(target = "skuDimension", source = "skuDimension", qualifiedByName = "codeToFlag")
    @Mapping(target = "required", source = "requiredFlag", qualifiedByName = "codeToFlag")
    AttributeTemplate toDomain(AttributeTemplatePO po);

    /** 未提供标记按领域默认值 false 写入 0。 */
    @Named("flagToCode")
    default Integer toCode(Boolean flag) {
        return Boolean.TRUE.equals(flag) ? 1 : 0;
    }

    /** 负责人确认 SQL NULL 兼容 false，非 0/1 的损坏值仍报持久化异常。 */
    @Named("codeToFlag")
    default Boolean toFlag(Integer code) {
        if (code == null || code == 0) {
            return false;
        }
        if (code == 1) {
            return true;
        }
        throw new BizException(ErrorCode.INTERNAL_ERROR, "属性模板布尔标记持久化数据异常");
    }
}
