package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 在属性模板领域对象和数据库记录之间转换。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplatePOConverter {

    /** MapStruct 生成的转换器实例，由属性模板仓储直接使用。 */
    AttributeTemplatePOConverter INSTANCE = Mappers.getMapper(AttributeTemplatePOConverter.class);

    /** 把选项列表写成 JSON 文本。 */
    ObjectWriter OPTIONS_WRITER = new ObjectMapper().writer();

    /** 把数据库里的 JSON 数组读成字符串列表，整段文本须是一个 JSON 值。 */
    ObjectReader OPTIONS_READER = new ObjectMapper()
            .readerFor(new TypeReference<List<String>>() {})
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    /**
     * 把业务代码里的属性模板转成可入库的对象。
     *
     * @param template 要保存的模板
     * @return 对应的数据库对象，传入 null 时返回 null
     */
    AttributeTemplatePO toPO(AttributeTemplate template);

    /**
     * 把查到的数据库记录转成业务代码使用的属性模板。
     *
     * @param po 从数据库查到的模板
     * @return 对应的领域对象，传入 null 时返回 null
     */
    AttributeTemplate toDomain(AttributeTemplatePO po);

    /**
     * 把选项列表转成 JSON。空列表写成 []，null 保持为 null。
     *
     * @param options 模板的可选值
     * @return 写入 options 列的 JSON 文本
     */
    default String optionsToJson(List<String> options) {
        if (options == null) {
            return null;
        }
        try {
            return OPTIONS_WRITER.writeValueAsString(options);
        } catch (JsonProcessingException exception) {
            throw optionsError("属性模板选项无法保存为 JSON", exception);
        }
    }

    /**
     * 把 options 列中的 JSON 还原成列表。数据库中的空值保持为 null。
     *
     * @param json 数据库中的选项文本
     * @return 可选值列表
     */
    default List<String> optionsFromJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            return OPTIONS_READER.readValue(json);
        } catch (JsonProcessingException exception) {
            throw optionsError("属性模板选项无法从 JSON 读取", exception);
        }
    }

    /**
     * 把布尔标记转成数据库里的 1 或 0。空值保持为 null。
     *
     * @param flag 是否启用该标记
     * @return 数据库里的标记值
     */
    default Integer flagToCode(Boolean flag) {
        if (flag == null) {
            return null;
        }
        return flag ? CommonStatus.ENABLED.getCode() : CommonStatus.DISABLED.getCode();
    }

    /**
     * 把数据库里的 1 或 0 转回 true 或 false。空值保持为 null。
     *
     * @param code 数据库里的标记值
     * @return 对应的布尔值
     */
    default Boolean flagFromCode(Integer code) {
        return code == null ? null : CommonStatus.from(code) == CommonStatus.ENABLED;
    }

    /** 统一抛出业务异常，同时保留 Jackson 报错供排查。 */
    private static BizException optionsError(String message, JsonProcessingException cause) {
        BizException error = new BizException(ErrorCode.INTERNAL_ERROR, message);
        error.initCause(cause);
        return error;
    }
}
