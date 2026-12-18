package com.xingyun.training.product.application.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

/**
 * <p> @description 严格整型反序列化器：仅接受 JSON 整数，拒绝小数静默截断。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
public class StrictIntegerDeserializer extends JsonDeserializer<Integer> {

    /** 仅接受整数 Token，小数或非数字输入抛出反序列化异常以触发 HTTP 400。 */
    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            return parser.getIntValue();
        }
        return (Integer) context.handleUnexpectedToken(Integer.class, parser);
    }
}
