package com.xingyun.training.product.common.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;

import java.util.List;
import java.util.Map;

/**
 * <p> @description JSON 序列化工具：用于属性值、可选值等 TEXT 字段与对象之间的转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class JsonUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonUtils() {
    }

    /** 将对象序列化为 JSON 字符串。null 返回 null。 */
    public static String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 将 JSON 字符串解析为 Map。空字符串返回 null。 */
    public static Map<String, String> toMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, new TypeReference<Map<String, String>>() {
            });
        } catch (Exception e) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 将 JSON 字符串解析为字符串列表。空字符串返回 null。 */
    public static List<String> toList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }
}
