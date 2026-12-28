package com.xingyun.training.pay.application.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JSON 整数契约：禁止把 1.5 件等小数静默截断成整数。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Configuration
public class JacksonConfig {

    /** 配置服务端实际使用的 ObjectMapper，保留其他 Boot 默认设置。 */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer integerContractCustomizer() {
        return builder -> builder.featuresToDisable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }
}
