package com.xingyun.training.product.application.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 商品域 JSON 输入配置，落实方案中“整数参数传小数应返回400”的约定。 */
@Configuration
public class JacksonConfig {

    /**
     * 禁止 Jackson 将 1.5 静默截断成整数 1；对本商品服务的 JSON 整数属性统一生效。
     * 不替换自动配置的 ObjectMapper，也不改动其他服务的反序列化设置。
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer rejectFractionalIntegerInput() {
        return builder -> builder.featuresToDisable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }
}
