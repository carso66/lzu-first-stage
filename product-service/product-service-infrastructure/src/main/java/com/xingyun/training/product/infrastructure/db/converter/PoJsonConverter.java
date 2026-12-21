package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 持久化层 JSON 字段往返转换工具，供 POConverter 复用。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Slf4j
final class PoJsonConverter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private static final TypeReference<LinkedHashMap<String, String>> STRING_MAP_TYPE = new TypeReference<>() {
    };

    private PoJsonConverter() {
    }

    /** 将字符串列表序列化为 JSON 数组字符串。 */
    static String toJson(List<String> list) {
        if (list == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(list);
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize options list to JSON", ex);
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /** 将 JSON 数组字符串反序列化为字符串列表。 */
    static List<String> toStringList(String json) {
        if (json == null) {
            return null;
        }
        if (json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, STRING_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            log.error("Failed to deserialize options JSON to list", ex);
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /** 将字符串键值映射序列化为 JSON 对象字符串。 */
    static String toJson(Map<String, String> map) {
        if (map == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize attributes map to JSON", ex);
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    /** 将 JSON 对象字符串反序列化为字符串键值映射。 */
    static Map<String, String> toStringMap(String json) {
        if (json == null) {
            return null;
        }
        if (json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, STRING_MAP_TYPE);
        } catch (JsonProcessingException ex) {
            log.error("Failed to deserialize attributes JSON to map", ex);
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
