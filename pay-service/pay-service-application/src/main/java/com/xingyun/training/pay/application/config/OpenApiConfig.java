package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.domain.constants.AuthConstants;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description 支付服务 Swagger 文档与 Bearer JWT 鉴权声明。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Configuration
public class OpenApiConfig {

    /** 注册 API 元信息与默认 Bearer 鉴权方案。 */
    @Bean
    public OpenAPI payServiceOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme(AuthConstants.OPENAPI_BEARER_SCHEME)
                .bearerFormat(AuthConstants.OPENAPI_BEARER_FORMAT);
        return new OpenAPI()
                .info(new Info().title("pay-service · 支付域 API").version("1.0.0"))
                .components(new Components().addSecuritySchemes(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement().addList(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME));
    }
}
