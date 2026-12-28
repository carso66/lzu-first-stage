package com.xingyun.training.product.application.config;

import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 对价格（分）、库存和状态等 JSON 整数执行严格绑定。 */
@Configuration(proxyBeanMethods = false)
public class ProductJacksonConfig {
    @Bean
    Jackson2ObjectMapperBuilderCustomizer requireJsonIntegers() {
        return builder -> builder.postConfigurer(mapper -> mapper.coercionConfigFor(LogicalType.Integer)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail));
    }
}
