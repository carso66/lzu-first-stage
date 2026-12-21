package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.mapstruct.Named;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 商品属性的专用存储编解码，不修改 HTTP 或属性模板的 Jackson 配置。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public final class ProductAttributesJsonConverter {
    /** 拒绝重复字段及尾随 JSON，避免损坏数据被覆盖或只解析一部分。 */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private ProductAttributesJsonConverter() {
    }

    /** null 映射规范写为 {}；由 JSON 库处理中文、转义和 null 属性值。 */
    @Named("attributesToJson")
    public static String toJson(Map<String, String> attributes) {
        try {
            return JSON.writeValueAsString(attributes == null ? Map.of() : attributes);
        } catch (JsonProcessingException exception) {
            // 只暴露固定安全语义，不将原属性数据或底层异常返回给调用者。
            throw invalidAttributes();
        }
    }

    /**
     * 按负责人确认，SQL NULL 读为独立空映射；其他值必须是完整 JSON 对象。
     * 每个值只能是字符串或 null，不把数字、布尔或嵌套对象悄悄转成字符串。
     */
    @Named("jsonToAttributes")
    public static Map<String, String> fromJson(String json) {
        if (json == null) {
            return new HashMap<>();
        }
        try {
            JsonNode root = JSON.readTree(json);
            if (root == null || !root.isObject()) {
                throw invalidAttributes();
            }
            Map<String, String> attributes = new HashMap<>();
            Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                JsonNode value = field.getValue();
                if (!value.isNull() && !value.isTextual()) {
                    throw invalidAttributes();
                }
                attributes.put(field.getKey(), value.isNull() ? null : value.textValue());
            }
            return attributes;
        } catch (JsonProcessingException exception) {
            throw invalidAttributes();
        }
    }

    private static BizException invalidAttributes() {
        return new BizException(ErrorCode.INTERNAL_ERROR);
    }
}
