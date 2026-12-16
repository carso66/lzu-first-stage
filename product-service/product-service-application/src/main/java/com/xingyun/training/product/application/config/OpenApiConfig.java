package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description 商品服务 Swagger 文档与 Bearer JWT 鉴权声明。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Configuration
public class OpenApiConfig {

    /** 注册 API 元信息与 Bearer 鉴权方案。 */
    @Bean
    public OpenAPI productOpenApi() {
        return new OpenAPI()
                .info(new Info().title("product-service · 商品域 API").version("1.0.0"))
                .components(new Components().addSecuritySchemes(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme(AuthConstants.OPENAPI_BEARER_SCHEME)
                        .bearerFormat(AuthConstants.OPENAPI_BEARER_FORMAT)))
                .addSecurityItem(new SecurityRequirement().addList(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME));
    }
}
