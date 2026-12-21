package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.mapstruct.Named;

import java.util.ArrayList;
import java.util.List;

/** 可选值列表与数据库 JSON 文本的专用转换，不改变 HTTP 使用的 Jackson 配置。 */
public final class AttributeOptionsJsonConverter {
    /** 配置后不再修改，可复用；拒绝一个完整数组后又跟随其他 JSON 的损坏数据。 */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private AttributeOptionsJsonConverter() {
    }

    /** 写入时 null 列表规范化为 []；由标准库转义中文、引号、反斜线等内容。 */
    @Named("optionsToJson")
    public static String toJson(List<String> options) {
        try {
            return JSON.writeValueAsString(options == null ? List.of() : options);
        } catch (JsonProcessingException exception) {
            // 不泄露原始数据，也不把内部转换失败伪装为调用方参数错误。
            throw invalidStoredOptions();
        }
    }

    /** SQL NULL 兼容为空列表；除此之外必须是仅含字符串或 null 成员的完整数组。 */
    @Named("jsonToOptions")
    public static List<String> fromJson(String json) {
        if (json == null) {
            return new ArrayList<>();
        }
        try {
            JsonNode root = JSON.readTree(json);
            if (root == null || !root.isArray()) {
                throw invalidStoredOptions();
            }
            List<String> options = new ArrayList<>(root.size());
            for (JsonNode item : root) {
                // 不依赖 Jackson 的数字/布尔转字符串宽松转换，避免掩盖存储类型错误。
                if (!item.isNull() && !item.isTextual()) {
                    throw invalidStoredOptions();
                }
                options.add(item.isNull() ? null : item.textValue());
            }
            return options;
        } catch (JsonProcessingException exception) {
            throw invalidStoredOptions();
        }
    }

    /** 存储数据错误统一归为 500；SQL NULL 之外的坏值不能静默变成空列表。 */
    private static BizException invalidStoredOptions() {
        return new BizException(ErrorCode.INTERNAL_ERROR, "属性模板可选值持久化数据异常");
    }
}
