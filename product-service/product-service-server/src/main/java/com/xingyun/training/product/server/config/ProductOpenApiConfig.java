package com.xingyun.training.product.server.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger 使用 W1 登录签发的 JWT 调用商品接口。 */
@Configuration(proxyBeanMethods = false)
public class ProductOpenApiConfig {
    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI productOpenApi() {
        return new OpenAPI()
                .info(new Info().title("商品服务").version("W2"))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
