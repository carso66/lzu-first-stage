package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

import java.util.List;
import java.util.Map;

/**
 * <p> @description PO 中的 JSON 文本与领域集合之间的编解码；
 * <p> 只用于「同层持久化」的序列化，不承担任何业务语义。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class JsonCodec {

    /** JSON 工具，线程安全可复用 */
    private static final ObjectMapper MAPPER = new ObjectMapper();
    /** 字符串列表类型 */
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() { };
    /** 字符串字典类型 */
    private static final TypeReference<Map<String, String>> STRING_MAP = new TypeReference<>() { };

    private JsonCodec() {
    }

    /**
     * 字符串列表转 JSON；入参为 null 时返回 null，保持列为空。
     */
    public static String writeList(List<String> values) {
        if (values == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * JSON 转字符串列表；null 或空白返回 null。
     */
    public static List<String> readList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, STRING_LIST);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 字符串字典转 JSON；入参为 null 时返回 null。
     */
    public static String writeMap(Map<String, String> values) {
        if (values == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * JSON 转字符串字典；null 或空白返回 null。
     */
    public static Map<String, String> readMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, STRING_MAP);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
