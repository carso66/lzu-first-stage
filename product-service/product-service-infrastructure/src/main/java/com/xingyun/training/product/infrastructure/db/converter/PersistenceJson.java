package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

/**
 * 给持久化转换器共用的 JSON 读写方法。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
final class PersistenceJson {

    /** 创建和配置 JSON 读写器使用的 Jackson 实例。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 把 Java 对象写成 JSON 文本。 */
    private static final ObjectWriter WRITER = MAPPER.writer();

    private PersistenceJson() {
    }

    /** 为指定类型准备读取器，要求整段文本只有一个 JSON 值。 */
    static ObjectReader readerFor(TypeReference<?> type) {
        return MAPPER.readerFor(type).with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    /** 把字段值写成 JSON。空值交给数据库按 null 保存。 */
    static String write(Object value, String errorMessage) {
        if (value == null) {
            return null;
        }
        try {
            return WRITER.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw conversionError(errorMessage, exception);
        }
    }

    /** 按读取器指定的类型读回字段，数据库中的 null 仍返回 null。 */
    static <T> T read(ObjectReader reader, String json, String errorMessage) {
        if (json == null) {
            return null;
        }
        try {
            return reader.readValue(json);
        } catch (JsonProcessingException exception) {
            throw conversionError(errorMessage, exception);
        }
    }

    /** 用业务错误码报告转换失败，并保留原始报错供排查。 */
    private static BizException conversionError(String message, JsonProcessingException cause) {
        BizException error = new BizException(ErrorCode.INTERNAL_ERROR, message);
        error.initCause(cause);
        return error;
    }
}
